package zhang.music.pojo.dto;

import lombok.Data;

/**
 * 歌手数据传输对象（用于新增和编辑歌手）
 */
@Data
public class ArtistDTO {
    
    /**
     * 歌手 ID（编辑时必填）
     */
    private Integer id;
    
    /**
     * 歌手名（必填）
     */
    private String name;
    
    /**
     * 头像 URL（可选）
     */
    private String avatar;
    
    /**
     * 地区 ID（必填）
     */
    private Integer regionId;
    
    /**
     * 类型：1-男 2-女 3-组合（必填）
     */
    private Integer type;
    
    /**
     * 简介（可选）
     */
    private String description;
}
