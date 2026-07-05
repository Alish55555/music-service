package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 消息表
 */
@Data
@TableName("message")
public class Message {
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 会话 ID（外键关联 conversation 表）
     */
    private Integer conversationId;
    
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
     * 是否已读：0-未读，1-已读
     */
    private Integer isRead;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
