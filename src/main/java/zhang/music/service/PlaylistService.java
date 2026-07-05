package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.dto.PlaylistDTO;
import zhang.music.pojo.po.Playlist;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.PlaylistVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.SongVO;

import java.util.List;

/**
 * 歌单服务接口（后台管理）
 */
public interface PlaylistService extends IService<Playlist> {
    
    /**
     * 分页查询歌单列表
     */
    QueryPageVO<PlaylistVO> PageQuery(QueryPage queryPage);
    
    /**
     * 根据歌单 ID 查询所有歌曲
     */
    List<SongVO> getSongsByPlaylistId(Integer playlistId);
    
    /**
     * 新增歌单
     * @param playlistDTO 歌单信息
     * @param status 状态（0-下架，1-上架）
     * @return 新插入的歌单ID
     */
    Integer addPlaylist(PlaylistDTO playlistDTO, Integer status);
    
    /**
     * 修改歌单
     */
    void updatePlaylist(PlaylistDTO playlistDTO);
    
    /**
     * 删除歌单（支持单个或批量）
     */
    void delete(List<Integer> ids);
    
    /**
     * 更改歌单状态（支持批量）
     * @param ids 歌单 ID 列表
     * @param status 状态（0-下架，1-上架）
     */
    void changeStatus(List<Integer> ids, Integer status);
    
    /**
     * 根据播放量和启用状态查询前 10 名热门歌单
     * @param status 歌单状态（0-下架，1-上架）
     * @return 热门歌单列表
     */
    List<PlaylistVO> getTop20ByPlayCountAndStatus(Integer status);
    
    /**
     * 查询当前用户所有歌单
     * @return 歌单列表
     */
    List<PlaylistVO> getMyPlaylists();
    
    /**
     * 添加歌曲到歌单
     * @param playlistId 歌单ID
     * @param songId 歌曲ID
     */
    void addSongToPlaylist(Integer playlistId, Integer songId);
    
    /**
     * 从歌单移除歌曲
     * @param playlistId 歌单ID
     * @param songId 歌曲ID
     */
    void removeSongFromPlaylist(Integer playlistId, Integer songId);
    
    /**
     * 根据分类ID查询歌单列表（只返回上架的歌单）
     * @param categoryId 分类ID，如果为null则返回所有分类的歌单
     * @return 歌单列表
     */
    List<PlaylistVO> getPlaylistsByCategoryId(Integer categoryId);
}
