package zhang.music.pojo.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 歌手视图对象（用于返回歌手数据给前端）
 */
@Data
public class ArtistVO {
    
    /**
     * 歌手 ID
     */
    private Integer id;
    
    /**
     * 歌手名
     */
    private String name;
    
    /**
     * 头像 URL
     */
    private String avatar;

    /**
     * 简介
     */
    private String description;

    /**
     * 地区 ID（外键关联 region 表）
     */
    private Integer regionId;

    /**
     * 地区名称
     */
    private String regionName;
    
    /**
     * 类型：1-男 2-女 3-组合
     */
    private Integer type;
    
    /**
     * 歌曲数量
     */
    private Integer songCount;
    
    /**
     * 状态：0-禁用 1-正常
     */
    private Integer status;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
