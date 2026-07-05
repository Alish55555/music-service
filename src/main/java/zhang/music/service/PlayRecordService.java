package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.po.PlayRecord;
import zhang.music.pojo.vo.SongVO;

import java.util.List;

/**
 * 播放记录服务接口（用户端）
 */
public interface PlayRecordService extends IService<PlayRecord> {
    
    /**
     * 添加歌曲到播放记录
     * @param songId 歌曲ID
     */
    void addPlayRecord(Integer songId);
    
    /**
     * 查询当前用户的最近播放歌曲列表
     * @return 歌曲列表（按播放时间倒序）
     */
    List<SongVO> getMyRecentSongs();
    
    /**
     * 删除指定歌曲的播放记录
     * @param songId 歌曲ID
     */
    void deleteRecentSong(Integer songId);
    
    /**
     * 清空当前用户的所有播放记录
     */
    void clearAllRecentSongs();
}
