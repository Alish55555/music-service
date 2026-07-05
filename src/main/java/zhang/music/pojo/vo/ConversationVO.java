package zhang.music.pojo.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 会话 VO
 */
@Data
public class ConversationVO {
    
    /**
     * 会话 ID
     */
    private Integer id;
    
    /**
     * 对方用户 ID
     */
    private Integer otherUserId;
    
    /**
     * 对方昵称
     */
    private String otherUserNickname;
    
    /**
     * 对方头像
     */
    private String otherUserAvatar;
    
    /**
     * 最后一条消息内容
     */
    private String lastMessage;
    
    /**
     * 最后消息时间
     */
    private LocalDateTime lastTime;
    
    /**
     * 当前用户的未读消息数
     */
    private Integer unreadCount;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
