package zhang.music.pojo.vo;

import lombok.Data;

/**
 * 歌曲下载 VO 类
 */
@Data
public class SongDownloadVO {
    
    /**
     * 歌曲下载 URL
     */
    private String url;
    
    /**
     * 下载文件名（格式：歌曲名-歌手名.mp3）
     */
    private String fileName;
}
