package zhang.music.pojo.vo;

import lombok.Data;

/**
 * 播放队列中的歌曲信息
 */
@Data
public class PlayQueueSongVO {
    
    /**
     * 歌曲 ID
     */
    private Long id;
    
    /**
     * 歌曲名称
     */
    private String name;
    
    /**
     * 艺术家/歌手名称
     */
    private String artistName;
    
    /**
     * 封面图片 URL
     */
    private String cover;
    
    /**
     * 歌曲时长（秒）
     */
    private Integer duration;
    
    /**
     * 歌曲 URL（音频文件路径）
     */
    private String url;
    
    /**
     * 歌词 URL
     */
    private String lrc;
}
