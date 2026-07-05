package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import zhang.music.pojo.po.Artist;

/**
 * 歌手 Mapper 接口
 */
@Mapper
public interface ArtistMapper extends BaseMapper<Artist> {
    
}
