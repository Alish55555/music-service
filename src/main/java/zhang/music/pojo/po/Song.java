package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 歌曲表
 */
@Data
@TableName("song")
public class Song {
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 歌曲名称
     */
    private String name;
    
    /**
     * 艺术家/歌手 id
     */
    private Integer artistId;
    
    /**
     * 分类 ID（外键关联 category 表）
     */
    private Integer categoryId;
    
    /**
     * 歌曲 URL（音频文件路径）
     */
    private String url;

    /**
     * 歌词 URL
     */
    private String lrc;
    
    /**
     * 封面图片 URL
     */
    private String cover;
    
    /**
     * 歌曲时长（秒）
     */
    private Integer duration;
    
    /**
     * 播放次数
     */
    private Integer playCount;
    
    /**
     * 下载次数
     */
    private Integer downloadCount;
    
    /**
     * 状态：0-下架，1-上架
     */
    private Integer status;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
