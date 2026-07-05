package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 会话表
 */
@Data
@TableName("conversation")
public class Conversation {
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 用户1 ID
     */
    private Integer user1Id;
    
    /**
     * 用户2 ID
     */
    private Integer user2Id;
    
    /**
     * 最后一条消息内容
     */
    private String lastMessage;
    
    /**
     * 最后消息时间
     */
    private LocalDateTime lastTime;
    
    /**
     * 状态：0-正常，1-已删除等
     */
    private Integer status;
    
    /**
     * 用户1的未读消息数
     */
    private Integer unreadCountUser1;
    
    /**
     * 用户2的未读消息数
     */
    private Integer unreadCountUser2;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
