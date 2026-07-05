package zhang.music.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 聊天消息 DTO（WebSocket 和 Kafka 传输用）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 发送者用户 ID
     */
    private Integer senderId;
    
    /**
     * 接收者用户 ID
     */
    private Integer receiverId;
    
    /**
     * 消息内容
     */
    private String content;
    
    /**
     * 发送者昵称
     */
    private String senderNickname;
    
    /**
     * 发送者头像 URL
     */
    private String senderAvatar;
}
