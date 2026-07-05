package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.po.Message;
import zhang.music.pojo.vo.MessageVO;

import java.util.List;

/**
 * 消息服务接口
 */
public interface MessageService extends IService<Message> {
    
    /**
     * 发送消息（智能路由：在线用户直接推送，离线用户走Kafka）
     * @param senderId 发送者ID
     * @param receiverId 接收者ID
     * @param content 消息内容
     */
    void sendMessage(Integer senderId, Integer receiverId, String content);
    
    /**
     * 获取会话的消息列表
     * @param conversationId 会话ID
     * @param currentUserId 当前用户ID
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 消息列表
     */
    List<MessageVO> getConversationMessages(Integer conversationId, Integer currentUserId, Integer pageNum, Integer pageSize);
    
    /**
     * 标记消息为已读
     * @param conversationId 会话ID
     * @param userId 用户ID
     */
    void markMessagesAsRead(Integer conversationId, Integer userId);
}
