package zhang.music.pojo.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 歌单 VO 类
 */
@Data
public class PlaylistVO {

    /**
     * 歌单 ID
     */
    private Integer id;

    /**
     * 歌单名称
     */
    private String name;
    
    /**
     * 歌单简介
     */
    private String description;

    /**
     * 创建人名称
     */
    private String creatorName;

    /**
     * 分类名称
     */
    private String categoryName;

    /**
     * 该歌单下第一首歌曲封面 URL
     */
    private String cover;

    /**
     * 歌曲数量
     */
    private Integer songCount;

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
