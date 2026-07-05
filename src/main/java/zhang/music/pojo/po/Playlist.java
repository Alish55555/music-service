package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 歌单表
 */
@Data
@TableName("playlist")
public class Playlist {
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 创建用户 ID（外键关联 user 表）
     */
    private Integer userId;
    
    /**
     * 歌单名称
     */
    private String name;
    
    /**
     * 歌单简介
     */
    private String description;
    
    /**
     * 分类 ID（外键关联 category 表）
     */
    private Integer categoryId;

    /**
     * 播放次数
     */
    private Integer playCount;

    /**
     * 状态：0-下架，1-上架
     */
    private Integer status;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
