package zhang.music.service;

import zhang.music.pojo.vo.PlayQueueSongVO;

import java.util.List;

public interface PlayQueueService {
    
    /**
     * 获取用户播放队列（包含完整歌曲信息）
     * @param userId 用户ID
     * @return 歌曲信息列表
     */
    List<PlayQueueSongVO> getQueueWithSongs(Long userId);
    
    /**
     * 批量添加歌曲到播放队列
     * @param userId 用户ID
     * @param songIds 歌曲ID列表
     */
    void addSongsToQueue(Long userId, List<Long> songIds);
    
    /**
     * 从播放队列中删除单个歌曲
     * @param userId 用户ID
     * @param songId 歌曲ID
     */
    void removeSongFromQueue(Long userId, Long songId);
    
    /**
     * 清空用户播放队列
     * @param userId 用户ID
     */
    void clearQueue(Long userId);
    
    /**
     * 移动歌曲位置（拖动调整顺序）
     * @param userId 用户ID
     * @param songId 要移动的歌曲ID
     * @param targetIndex 目标位置索引
     * @return 是否成功
     */
    boolean moveSongV2(Long userId, Long songId, int targetIndex);
}