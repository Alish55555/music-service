package zhang.music.pojo.vo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 分类 VO 类
 */
@Data
public class CategoryVO {

    /**
     * 分类id
     */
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
     * 关联数量
     */
    private Integer connectCount;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
