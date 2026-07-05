package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 分类表
 */
@Data
@TableName("category")
public class Category {
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 分类名称
     */
    private String name;
    
    /**
     * 分类描述
     */
    private String description;
    
    /**
     * 分类类型：1-歌曲分类 2-歌单分类
     */
    private Byte type;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
