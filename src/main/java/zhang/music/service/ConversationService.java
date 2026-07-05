package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.po.Conversation;
import zhang.music.pojo.vo.ConversationVO;

import java.util.List;

/**
 * 会话服务接口
 */
public interface ConversationService extends IService<Conversation> {
    
    /**
     * 获取或创建会话
     * @param user1Id 用户1 ID
     * @param user2Id 用户2 ID
     * @return 会话ID
     */
    Integer getOrCreateConversation(Integer user1Id, Integer user2Id);
    
    /**
     * 获取用户的会话列表
     * @param userId 用户ID
     * @return 会话列表
     */
    List<ConversationVO> getUserConversations(Integer userId);
    
    /**
     * 更新会话最后消息
     * @param conversationId 会话ID
     * @param lastMessage 最后消息内容
     * @param lastTime 最后消息时间
     */
    void updateLastMessage(Integer conversationId, String lastMessage, java.time.LocalDateTime lastTime);
    
    /**
     * 增加未读消息数
     * @param conversationId 会话ID
     * @param userId 用户ID（接收者）
     */
    void incrementUnreadCount(Integer conversationId, Integer userId);
    
    /**
     * 清空未读消息数
     * @param conversationId 会话ID
     * @param userId 用户ID
     */
    void clearUnreadCount(Integer conversationId, Integer userId);
}
