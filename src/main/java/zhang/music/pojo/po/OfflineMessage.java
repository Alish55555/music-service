package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 离线消息实体类
 */
@Data
@TableName("offline_message")
public class OfflineMessage implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 主键 ID
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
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
     * 是否已读（0-未读，1-已读）
     */
    private Integer isRead;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
