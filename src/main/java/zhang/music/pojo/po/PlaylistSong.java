package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 歌单 - 歌曲关系表（中间表）
 */
@Data
@TableName("playlist_song")
public class PlaylistSong {
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 歌单 ID（外键关联 playlist 表）
     */
    private Integer playlistId;
    
    /**
     * 歌曲 ID（外键关联 song 表）
     */
    private Integer songId;
}
