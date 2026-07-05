package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import zhang.music.pojo.po.PlaylistSong;

/**
 * 歌单歌曲关系 Mapper 接口
 */
@Mapper
public interface PlaylistSongMapper extends BaseMapper<PlaylistSong> {
    
}
