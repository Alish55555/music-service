package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 喜欢表
 */
@Data
@TableName("favorite")
public class Favorite {
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 用户 ID（外键关联 user 表）
     */
    private Integer userId;
    
    /**
     * 歌曲 ID（外键关联 song 表）
     */
    private Integer songId;
    
    /**
     * 创建时间（收藏时间）
     */
    private LocalDateTime createTime;
}
