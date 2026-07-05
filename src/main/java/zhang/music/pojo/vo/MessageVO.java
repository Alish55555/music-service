package zhang.music.pojo.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 消息 VO
 */
@Data
public class MessageVO {
    
    /**
     * 消息 ID
     */
    private Integer id;
    
    /**
     * 会话 ID
     */
    private Integer conversationId;
    
    /**
     * 发送者用户 ID
     */
    private Integer senderId;
    
    /**
     * 发送者昵称
     */
    private String senderNickname;
    
    /**
     * 发送者头像
     */
    private String senderAvatar;
    
    /**
     * 接收者用户 ID
     */
    private Integer receiverId;
    
    /**
     * 消息内容
     */
    private String content;
    
    /**
     * 是否已读：0-未读，1-已读
     */
    private Integer isRead;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
