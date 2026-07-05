package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.po.Favorite;
import zhang.music.pojo.vo.SongVO;

import java.util.List;

/**
 * 喜欢服务接口（用户端）
 */
public interface FavoriteService extends IService<Favorite> {
    
    /**
     * 切换喜欢状态（喜欢/取消喜欢）
     * @param songId 歌曲ID
     * @return true-已喜欢，false-已取消喜欢
     */
    Boolean toggleFavorite(Integer songId);
    
    /**
     * 检查歌曲是否已喜欢
     * @param songId 歌曲ID
     * @return true-已喜欢，false-未喜欢
     */
    Boolean isFavorite(Integer songId);
    
    /**
     * 查询我喜欢的歌曲列表
     * @return 歌曲列表
     */
    List<SongVO> getMyFavorites();
}
