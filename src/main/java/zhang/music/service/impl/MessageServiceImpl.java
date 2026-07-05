package zhang.music.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import zhang.music.mapper.MessageMapper;
import zhang.music.mapper.OfflineMessageMapper;
import zhang.music.mapper.UserProfileMapper;
import zhang.music.manager.WebSocketSessionManager;
import zhang.music.pojo.dto.ChatMessageDTO;
import zhang.music.pojo.po.Message;
import zhang.music.pojo.po.OfflineMessage;
import zhang.music.pojo.po.UserProfile;
import zhang.music.pojo.vo.MessageVO;
import zhang.music.service.ConversationService;
import zhang.music.service.MessageService;
import zhang.music.service.impl.OfflineMessageServiceImpl;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 消息服务实现类
 */
@Slf4j
@Service
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {
    
    @Autowired
    private ConversationService conversationService;
    
    @Autowired
    private UserProfileMapper userProfileMapper;
    
    @Autowired
    private KafkaTemplate<String, ChatMessageDTO> kafkaTemplate;
    
    @Autowired
    private WebSocketSessionManager sessionManager;
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired
    private OfflineMessageMapper offlineMessageMapper;
    
    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("messagePersistExecutor")
    private java.util.concurrent.Executor messagePersistExecutor;
    
    /**
     * 发送消息（智能路由：在线用户直接推送，离线用户走Kafka）
     * 用户体验：在线用户瞬间收到消息，离线用户消息持久化后上线时推送
     */
    @Override
    public void sendMessage(Integer senderId, Integer receiverId, String content) {
        // 获取发送者信息
        UserProfile senderProfile = userProfileMapper.selectById(senderId);
        
        // 检查接收者是否在线
        if (sessionManager.isOnline(receiverId)) {
            // 用户在线：先通过WebSocket推送，再异步保存数据库
            log.info("用户 {} 在线，直接推送消息", receiverId);
            
            // 生成临时消息ID用于推送（前端展示用，不持久化）
            Long tempMessageId = System.currentTimeMillis();
            
            // 构建推送消息（先推送，提升响应速度）
            Map<String, Object> pushMessage = new HashMap<>();
            pushMessage.put("type", "CHAT_MESSAGE");
            pushMessage.put("messageId", tempMessageId); // 临时ID，前端用于消息去重和展示
            pushMessage.put("senderId", senderId);
            pushMessage.put("receiverId", receiverId);
            pushMessage.put("content", content);
            pushMessage.put("timestamp", System.currentTimeMillis());
            if (senderProfile != null) {
                pushMessage.put("senderNickname", senderProfile.getNickname());
                pushMessage.put("senderAvatar", senderProfile.getAvatar());
            }
            
            // 通过 STOMP 推送给指定用户
            messagingTemplate.convertAndSendToUser(
                receiverId.toString(),
                "/queue/messages",
                pushMessage
            );
            
            log.info("消息已推送给用户 {}, 临时ID: {}, 开始异步持久化", receiverId, tempMessageId);
            
            // 异步保存消息到数据库（使用专用线程池，不阻塞主流程）
            messagePersistExecutor.execute(() -> {
                try {
                    Message message = saveMessageToDatabaseSync(senderId, receiverId, content, senderProfile);
                    log.info("消息异步持久化完成，临时ID: {}, 真实ID: {}", tempMessageId, message.getId());
                } catch (Exception e) {
                    log.error("异步保存消息失败，发送者:{}, 接收者:{}, 临时ID:{}", senderId, receiverId, tempMessageId, e);
                }
            });
        } else {
            // 用户离线：发送到Kafka，由消费者处理离线消息存储
            log.info("用户 {} 离线，发送消息到Kafka", receiverId);
            
            // 构建 Kafka 消息
            ChatMessageDTO kafkaMessage = new ChatMessageDTO();
            kafkaMessage.setSenderId(senderId);
            kafkaMessage.setReceiverId(receiverId);
            kafkaMessage.setContent(content);
            if (senderProfile != null) {
                kafkaMessage.setSenderNickname(senderProfile.getNickname());
                kafkaMessage.setSenderAvatar(senderProfile.getAvatar());
            }
            
            // 发送到 Kafka（带超时控制）
            try {
                kafkaTemplate.send("chat-messages", receiverId.toString(), kafkaMessage)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            // 重试3次后仍然失败，降级处理：直接存入离线消息表
                            log.error("Kafka消息发送最终失败，降级存入离线消息表。发送者:{}, 接收者:{}, 内容:{}", 
                                senderId, receiverId, content, ex);
                            saveAsOfflineMessage(senderId, receiverId, content);
                        } else {
                            log.debug("Kafka消息发送成功，offset: {}", result.getRecordMetadata().offset());
                        }
                    });
            } catch (Exception e) {
                // 紧急降级：处理序列化失败、Topic不存在等立即失败的异常情况
                log.error("Kafka发送异常，立即降级存入离线消息表。发送者:{}, 接收者:{}", senderId, receiverId, e);
                saveAsOfflineMessage(senderId, receiverId, content);
            }
        }
    }
    
    /**
     * 同步保存消息到数据库（用于在线用户直接推送场景）
     */
    private Message saveMessageToDatabaseSync(Integer senderId, Integer receiverId, String content, UserProfile senderProfile) {
        try {
            Message message = new Message();
            message.setSenderId(senderId);
            message.setReceiverId(receiverId);
            message.setContent(content);
            message.setIsRead(0);
            message.setCreateTime(LocalDateTime.now());
            
            // 获取或创建会话
            Integer conversationId = conversationService.getOrCreateConversation(senderId, receiverId);
            message.setConversationId(conversationId);
            
            // 保存到数据库
            this.save(message);
            
            // 更新会话最后消息
            conversationService.updateLastMessage(conversationId, content, message.getCreateTime());
            
            // 增加接收者的未读数
            conversationService.incrementUnreadCount(conversationId, receiverId);
            
            log.info("消息已同步存入数据库，消息ID: {}", message.getId());
            return message;
        } catch (Exception e) {
            log.error("同步保存消息到数据库失败", e);
            throw new RuntimeException("保存消息失败", e);
        }
    }
    
    /**
     * 降级处理：当Kafka不可用时，直接存入离线消息表并同步到正式消息表
     */
    private void saveAsOfflineMessage(Integer senderId, Integer receiverId, String content) {
        try {
            LocalDateTime now = LocalDateTime.now();
            
            // 1. 获取或创建会话
            Integer conversationId = conversationService.getOrCreateConversation(senderId, receiverId);
            
            // 2. 存入正式消息表 (确保发送者刷新能看到历史记录)
            Message message = new Message();
            message.setConversationId(conversationId);
            message.setSenderId(senderId);
            message.setReceiverId(receiverId);
            message.setContent(content);
            message.setIsRead(0);
            message.setCreateTime(now);
            this.save(message);
            
            // 3. 更新会话最后一条消息
            conversationService.updateLastMessage(conversationId, content, now);
            
            // 4. 增加接收者的未读数
            conversationService.incrementUnreadCount(conversationId, receiverId);
            
            // 5. 存入离线消息表 (确保用户上线时能收到推送)
            OfflineMessage offlineMessage = new OfflineMessage();
            offlineMessage.setSenderId(senderId);
            offlineMessage.setReceiverId(receiverId);
            offlineMessage.setContent(content);
            offlineMessage.setIsRead(0);
            offlineMessage.setCreateTime(now);
            offlineMessageMapper.insert(offlineMessage);
            
            log.info("降级处理完成：消息已存入正式表和离线表。消息ID: {}, 离线ID: {}", message.getId(), offlineMessage.getId());
        } catch (Exception e) {
            log.error("降级保存消息失败", e);
        }
    }
    
    /**
     * 获取会话的消息列表
     */
    @Override
    public List<MessageVO> getConversationMessages(Integer conversationId, Integer currentUserId, Integer pageNum, Integer pageSize) {
        // 分页查询消息
        Page<Message> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getConversationId, conversationId)
               .orderByAsc(Message::getCreateTime);
        
        Page<Message> messagePage = this.page(page, wrapper);
        
        // 转换为 VO
        return messagePage.getRecords().stream().map(msg -> {
            MessageVO vo = new MessageVO();
            vo.setId(msg.getId());
            vo.setConversationId(msg.getConversationId());
            vo.setSenderId(msg.getSenderId());
            vo.setReceiverId(msg.getReceiverId());
            vo.setContent(msg.getContent());
            vo.setIsRead(msg.getIsRead());
            vo.setCreateTime(msg.getCreateTime());
            
            // 获取发送者信息
            UserProfile profile = userProfileMapper.selectById(msg.getSenderId());
            if (profile != null) {
                vo.setSenderNickname(profile.getNickname());
                vo.setSenderAvatar(profile.getAvatar());
            }
            
            return vo;
        }).collect(Collectors.toList());
    }
    
    /**
     * 标记消息为已读
     */
    @Override
    public void markMessagesAsRead(Integer conversationId, Integer userId) {
        // 更新该会话中发送给当前用户的所有未读消息为已读
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getConversationId, conversationId)
               .eq(Message::getReceiverId, userId)
               .eq(Message::getIsRead, 0);
        
        List<Message> messages = this.list(wrapper);
        for (Message message : messages) {
            message.setIsRead(1);
            this.updateById(message);
        }
        
        // 清空未读数
        conversationService.clearUnreadCount(conversationId, userId);
    }
}
