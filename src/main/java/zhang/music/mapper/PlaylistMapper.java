package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import zhang.music.pojo.po.Playlist;

/**
 * 歌单 Mapper 接口
 */
@Mapper
public interface PlaylistMapper extends BaseMapper<Playlist> {
    
}
