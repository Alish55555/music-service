package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import zhang.music.pojo.po.Artist;
import zhang.music.pojo.po.Song;

/**
 * 歌曲 Mapper 接口
 */
@Mapper
public interface SongMapper extends BaseMapper<Song> {
    
    /**
     * 根据 ID 查询歌手信息
     * @param artistId 歌手 ID
     * @return 歌手实体
     */
    @Select("SELECT * FROM artist WHERE id = #{artistId}")
    Artist getArtistById(Integer artistId);
}
