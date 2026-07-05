package zhang.music.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import zhang.music.pojo.dto.ChatMessageDTO;
import zhang.music.pojo.po.Message;
import zhang.music.pojo.po.OfflineMessage;
import zhang.music.service.ConversationService;
import zhang.music.service.MessageService;
import zhang.music.service.impl.OfflineMessageServiceImpl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Kafka 消息消费者
 * 监听 chat-messages Topic，只处理离线消息存储
 * 在线用户的消息由发送端直接推送，不经过 Kafka
 */
@Slf4j
@Component
public class KafkaMessageConsumer {
    
    @Autowired
    private OfflineMessageServiceImpl offlineMessageService;
    
    @Autowired
    private MessageService messageService;
    
    @Autowired
    private ConversationService conversationService;
    
    /**
     * 监听聊天消息 Topic（批量处理 + 同步保存）
     * 一次拉取多条消息，批量保存为离线消息和正式消息，完成后确认
     * 优势：批量减少IO次数，同步确保消息不丢失
     * @param messages Kafka 消息列表
     * @param acknowledgment 手动确认
     */
    @KafkaListener(topics = "chat-messages", groupId = "music-chat-consumer-group")
    public void consumeChatMessage(List<ChatMessageDTO> messages, Acknowledgment acknowledgment) {
        if (messages == null || messages.isEmpty()) {
            acknowledgment.acknowledge();
            return;
        }
        
        try {
            // 批量转换为离线消息对象
            List<OfflineMessage> offlineMessages = messages.stream().map(msg -> {
                OfflineMessage offlineMessage = new OfflineMessage();
                offlineMessage.setSenderId(msg.getSenderId());
                offlineMessage.setReceiverId(msg.getReceiverId());
                offlineMessage.setContent(msg.getContent());
                offlineMessage.setIsRead(0);
                offlineMessage.setCreateTime(LocalDateTime.now());
                return offlineMessage;
            }).collect(Collectors.toList());
            
            // 批量保存到离线消息表
            offlineMessageService.saveBatch(offlineMessages);
            
            // 批量转换为正式消息对象
            List<Message> formalMessages = messages.stream().map(msg -> {
                Message message = new Message();
                message.setSenderId(msg.getSenderId());
                message.setReceiverId(msg.getReceiverId());
                message.setContent(msg.getContent());
                message.setIsRead(0);
                message.setCreateTime(LocalDateTime.now());
                return message;
            }).collect(Collectors.toList());
            
            // 先为每条消息设置会话ID
            for (Message message : formalMessages) {
                // 获取或创建会话
                Integer conversationId = conversationService.getOrCreateConversation(
                    message.getSenderId(), message.getReceiverId()
                );
                message.setConversationId(conversationId);
            }
            
            // 批量保存到正式消息表
            messageService.saveBatch(formalMessages);
            
            // 批量更新会话信息
            for (Message message : formalMessages) {
                // 更新会话最后一条消息
                conversationService.updateLastMessage(message.getConversationId(), message.getContent(), message.getCreateTime());
                
                // 增加接收者的未读数
                conversationService.incrementUnreadCount(message.getConversationId(), message.getReceiverId());
            }
            
            // 保存成功后才确认消息（确保不丢失）
            acknowledgment.acknowledge();
            
            log.info("✅ 批量保存离线消息和正式消息成功并确认: 数量={}, 发送者列表={}",
                offlineMessages.size(),
                messages.stream().map(ChatMessageDTO::getSenderId).distinct().limit(5).collect(Collectors.toList()));
        } catch (Exception e) {
            log.error("❌ 批量处理Kafka消息失败", e);
            // 不确认消息，让Kafka重试
            throw e;
        }
    }
}
