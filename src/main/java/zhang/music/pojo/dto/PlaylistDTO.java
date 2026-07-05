package zhang.music.pojo.dto;

import lombok.Data;

/**
 * 歌单数据传输对象（用于新增和修改歌单）
 */
@Data
public class PlaylistDTO {
    
    /**
     * 歌单 ID（修改时必填）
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
     * 分类 ID
     */
    private Integer categoryId;
}
