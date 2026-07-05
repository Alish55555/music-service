package zhang.music.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import zhang.music.pojo.dto.ChatMessageDTO;
import zhang.music.pojo.po.Message;
import zhang.music.pojo.po.OfflineMessage;
import zhang.music.service.ConversationService;
import zhang.music.service.MessageService;
import zhang.music.service.impl.OfflineMessageServiceImpl;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 死信队列消费者
 * 处理重试失败的消息，将其持久化到数据库
 */
@Slf4j
@Component
public class DlqKafkaMessageConsumer {

    @Autowired
    private OfflineMessageServiceImpl offlineMessageService;
    
    @Autowired
    private MessageService messageService;
    
    @Autowired
    private ConversationService conversationService;

    /**
     * 处理死信队列中的消息
     * 当主消费者重试失败后，消息会被发送到这里
     */
    @KafkaListener(topics = "chat-messages.DLT", groupId = "dlq-chat-consumer-group")
    public void consumeDlqMessage(List<ChatMessageDTO> messages, Acknowledgment acknowledgment) {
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
            }).toList();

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
            }).toList();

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

            // 保存成功后确认消息
            acknowledgment.acknowledge();

            log.info("✅ 死信队列消息处理成功: 数量={}, 发送者列表={}",
                    offlineMessages.size(),
                    messages.stream().map(ChatMessageDTO::getSenderId).distinct().limit(5).toList());
        } catch (Exception e) {
            log.error("❌ 死信队列消息处理失败", e);
            // 不确认消息，让Kafka重试
            throw e;
        }
    }
}