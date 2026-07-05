package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.dto.SongDTO;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.po.Song;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.SongVO;

import java.util.List;

/**
 * 歌曲服务接口（后台管理）
 */
public interface SongService extends IService<Song> {
    
    /**
     * 分页查询歌曲列表
     */
    QueryPageVO<SongVO> pageQuery(QueryPage queryPage);
    
    /**
     * 新增歌曲
     */
    void addSong(SongDTO songDTO);
    
    /**
     * 修改歌曲
     */
    void updateSong(SongDTO songDTO);
    
    /**
     * 删除歌曲（支持单个或批量）
     */
    void delete(List<Integer> ids);
    
    /**
     * 更改歌曲状态（支持批量）
     * @param ids 歌曲 ID 列表
     * @param status 状态（0-下架，1-上架）
     */
    void changeStatus(List<Integer> ids, Integer status);
    
    /**
     * 根据播放量和启用状态查询前 20 名热门歌曲
     * @param status 歌曲状态（0-下架，1-上架）
     * @return 热门歌曲列表
     */
    List<SongVO> getTop20ByPlayCountAndStatus(Integer status);
    
    /**
     * 增加歌曲下载次数
     * @param songId 歌曲ID
     */
    void incrementDownloadCount(Integer songId);
    
    /**
     * 根据歌手ID查询该歌手的全部歌曲
     * @param artistId 歌手ID
     * @return 歌曲列表
     */
    List<SongVO> getSongsByArtistId(Integer artistId);
    
    /**
     * 根据类型查询排行榜（热歌榜、新歌榜、下载榜）
     * @param type 榜单类型：0-热歌榜（播放量），1-新歌榜（创建时间），2-下载榜（下载次数）
     * @param limit 返回数量，默认10
     * @return 排行榜歌曲列表
     */
    List<SongVO> getChartByType(Integer type, Integer limit);
}
