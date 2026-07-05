package zhang.music.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import zhang.music.mapper.OfflineMessageMapper;
import zhang.music.mapper.UserProfileMapper;
import zhang.music.pojo.po.Message;
import zhang.music.pojo.po.OfflineMessage;
import zhang.music.pojo.po.UserProfile;
import zhang.music.service.ConversationService;
import zhang.music.service.MessageService;
import zhang.music.service.OfflineMessageService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 离线消息服务实现类
 */
@Service
public class OfflineMessageServiceImpl extends ServiceImpl<OfflineMessageMapper, OfflineMessage> implements OfflineMessageService {
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired
    private UserProfileMapper userProfileMapper;
    
    @Autowired
    private MessageService messageService;
    
    @Autowired
    private ConversationService conversationService;
    
    /**
     * 获取用户的离线消息列表
     */
    @Override
    public List<OfflineMessage> getOfflineMessages(Integer userId) {
        LambdaQueryWrapper<OfflineMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OfflineMessage::getReceiverId, userId)
               .eq(OfflineMessage::getIsRead, 0)
               .orderByAsc(OfflineMessage::getCreateTime);
        
        return this.list(wrapper);
    }
    
    /**
     * 标记离线消息为已读并删除
     */
    @Override
    public void markAsReadAndDelete(Integer userId) {
        // 删除该用户的所有未读离线消息（因为已经推送了）
        LambdaQueryWrapper<OfflineMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OfflineMessage::getReceiverId, userId)
               .eq(OfflineMessage::getIsRead, 0);
        
        this.remove(wrapper);
    }
    
    /**
     * 获取用户未读离线消息数量
     */
    @Override
    public Integer getUnreadCount(Integer userId) {
        LambdaQueryWrapper<OfflineMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OfflineMessage::getReceiverId, userId)
               .eq(OfflineMessage::getIsRead, 0);
        
        return Math.toIntExact(this.count(wrapper));
    }
    
    /**
     * 推送离线消息给用户（用户上线时调用）
     * 流程：WebSocket推送 -> 更新会话未读数 -> 删除离线消息
     * 注意：Kafka消费者已将离线消息批量保存到message表，此处只需推送和清理
     * @param userId 用户ID
     */
    public void pushOfflineMessages(Integer userId) {
        // 获取所有离线消息
        List<OfflineMessage> offlineMessages = getOfflineMessages(userId);
        
        if (offlineMessages.isEmpty()) {
            return;
        }
        
        System.out.println("📨 为用户 " + userId + " 推送 " + offlineMessages.size() + " 条离线消息");
        
        // 逐条处理：推送 -> 更新会话
        for (OfflineMessage offlineMsg : offlineMessages) {
            try {
                // 1. 获取或创建会话
                Integer conversationId = conversationService.getOrCreateConversation(
                    offlineMsg.getSenderId(), offlineMsg.getReceiverId()
                );
                
                // 2. 增加接收者的未读数
                conversationService.incrementUnreadCount(conversationId, userId);
                
                // 3. 获取发送者信息并推送
                UserProfile senderProfile = userProfileMapper.selectById(offlineMsg.getSenderId());
                
                Map<String, Object> pushMessage = new HashMap<>();
                pushMessage.put("type", "OFFLINE_MESSAGE");
                pushMessage.put("senderId", offlineMsg.getSenderId());
                if (senderProfile != null) {
                    pushMessage.put("senderNickname", senderProfile.getNickname());
                    pushMessage.put("senderAvatar", senderProfile.getAvatar());
                }
                pushMessage.put("content", offlineMsg.getContent());
                pushMessage.put("timestamp", offlineMsg.getCreateTime().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
                
                messagingTemplate.convertAndSendToUser(
                    userId.toString(),
                    "/queue/messages",
                    pushMessage
                );
                
                System.out.println("✅ 离线消息已推送: senderId=" + offlineMsg.getSenderId());
            } catch (Exception e) {
                System.err.println("❌ 处理离线消息失败: " + e.getMessage());
                e.printStackTrace();
                // 继续处理下一条，不中断整个流程
            }
        }
        
        // 4. 所有消息推送完成后，删除离线消息
        markAsReadAndDelete(userId);
        
        System.out.println("✅ 离线消息推送完成，已删除离线记录");
    }
}
