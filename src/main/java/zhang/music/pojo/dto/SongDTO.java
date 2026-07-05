package zhang.music.pojo.dto;

import lombok.Data;

/**
 * 歌曲数据传输对象（用于新增和修改歌曲）
 */
@Data
public class SongDTO {
    
    /**
     * 歌曲 ID（修改时必填）
     */
    private Integer id;
    
    /**
     * 歌曲名称
     */
    private String name;
    
    /**
     * 艺术家/歌手名称
     */
    private String artistName;
    
    /**
     * 分类 ID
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
}
