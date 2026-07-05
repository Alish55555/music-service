package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 关注表
 */
@Data
@TableName("follow")
public class Follow {
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 谁关注的（关注者用户ID）
     */
    private Integer userId;
    
    /**
     * 被关注的人（被关注者用户ID）
     */
    private Integer followUserId;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
