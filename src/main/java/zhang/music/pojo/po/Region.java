package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 地区表（华语/欧美/日韩等）
 */
@Data
@TableName("region")
public class Region {
    
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 地区名称（华语/欧美/日韩等）
     */
    private String name;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
