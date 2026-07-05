package zhang.music.pojo.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 歌曲视图对象（用于返回歌曲数据给前端）
 */
@Data
public class SongVO {
    
    /**
     * 歌曲 ID
     */
    private Integer id;
    
    /**
     * 歌曲名称
     */
    private String name;
    
    /**
     * 艺术家/歌手 ID
     */
    private Integer artistId;
    
    /**
     * 艺术家/歌手名称
     */
    private String artistName;
    
    /**
     * 分类 ID
     */
    private Integer categoryId;
    
    /**
     * 分类名称
     */
    private String categoryName;
    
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
    
    /**
     * 播放时间（最近一次播放时间）
     */
    private LocalDateTime playTime;
}
