package zhang.music.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import zhang.music.mapper.ArtistMapper;
import zhang.music.mapper.SongMapper;
import zhang.music.pojo.po.Artist;
import zhang.music.pojo.po.Song;
import zhang.music.pojo.vo.PlayQueueSongVO;
import zhang.music.service.PlayQueueService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class PlayQueueServiceImpl implements PlayQueueService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private SongMapper songMapper;

    @Autowired
    private ArtistMapper artistMapper;

    private static final String PLAY_QUEUE_KEY_PREFIX = "user:playqueue:";
    private static final long QUEUE_EXPIRE_TIME = 24; // 队列过期时间（小时）

    @Override
    public List<PlayQueueSongVO> getQueueWithSongs(Long userId) {
        List<PlayQueueSongVO> result = new ArrayList<>();
        
        // 获取队列中的歌曲ID列表
        String key = PLAY_QUEUE_KEY_PREFIX + userId;
        List<Object> objects = redisTemplate.opsForList().range(key, 0, -1);
        
        List<Long> songIds = new ArrayList<>();
        if (objects != null && !objects.isEmpty()) {
            for (Object obj : objects) {
                if (obj instanceof Long) {
                    songIds.add((Long) obj);
                } else if (obj instanceof Integer) {
                    songIds.add(((Integer) obj).longValue());
                } else if (obj != null) {
                    try {
                        songIds.add(Long.valueOf(obj.toString()));
                    } catch (NumberFormatException e) {
                        // 忽略无法转换的值
                    }
                }
            }
        }
        
        if (songIds.isEmpty()) {
            return result;
        }
        
        // 批量查询歌曲信息
        Map<Long, Song> songMap = new HashMap<>();
        Map<Long, String> artistNameMap = new HashMap<>();
        for (Long songId : songIds) {
            Song song = songMapper.selectById(songId.intValue());
            if (song != null && song.getStatus() == 1) { // 只返回上架的歌曲
                songMap.put(songId, song);
                // 缓存歌手名称
                if (song.getArtistId() != null) {
                    Artist artist = artistMapper.selectById(song.getArtistId());
                    if (artist != null) {
                        artistNameMap.put(songId, artist.getName());
                    }
                }
            }
        }
        
        // 按照队列顺序组装数据
        for (Long songId : songIds) {
            Song song = songMap.get(songId);
            if (song != null) {
                PlayQueueSongVO vo = new PlayQueueSongVO();
                vo.setId(songId);
                vo.setName(song.getName());
                vo.setArtistName(artistNameMap.get(songId));
                vo.setCover(song.getCover());
                vo.setDuration(song.getDuration());
                vo.setUrl(song.getUrl());
                vo.setLrc(song.getLrc());
                result.add(vo);
            }
        }
        
        return result;
    }

    @Override
    public void addSongsToQueue(Long userId, List<Long> songIds) {
        String key = PLAY_QUEUE_KEY_PREFIX + userId;
        
        // 清空当前播放队列
        redisTemplate.delete(key);
        
        // 如果歌曲列表为空，直接返回
        if (songIds == null || songIds.isEmpty()) {
            return;
        }
        
        // 批量添加到列表右侧（尾部）
        for (Long songId : songIds) {
            redisTemplate.opsForList().rightPush(key, songId);
        }
        
        // 设置过期时间
        redisTemplate.expire(key, QUEUE_EXPIRE_TIME, TimeUnit.HOURS);
    }

    @Override
    public void removeSongFromQueue(Long userId, Long songId) {
        String key = PLAY_QUEUE_KEY_PREFIX + userId;
        
        // 获取当前队列
        List<Object> queue = redisTemplate.opsForList().range(key, 0, -1);
        if (queue == null || queue.isEmpty()) {
            return;
        }
        
        // 删除所有匹配的歌曲ID
        redisTemplate.opsForList().remove(key, 0, songId);
    }

    @Override
    public void clearQueue(Long userId) {
        String key = PLAY_QUEUE_KEY_PREFIX + userId;
        redisTemplate.delete(key);
    }

    @Override
    public boolean moveSongV2(Long userId, Long songId, int targetIndex) {
        String key = PLAY_QUEUE_KEY_PREFIX + userId;
        
        // 1️⃣ 一次性获取队列到内存
        List<Object> queue = redisTemplate.opsForList().range(key, 0, -1);
        if (queue == null || queue.isEmpty()) {
            return false;
        }
        
        // 2️⃣ 转换为 Long 列表并找到歌曲位置
        List<Long> queueIds = new ArrayList<>();
        int currentIndex = -1;
        for (int i = 0; i < queue.size(); i++) {
            Object item = queue.get(i);
            Long itemId = null;
            if (item instanceof Long) {
                itemId = (Long) item;
            } else if (item instanceof Integer) {
                itemId = ((Integer) item).longValue();
            } else if (item != null) {
                try {
                    itemId = Long.valueOf(item.toString());
                } catch (NumberFormatException e) {
                    queueIds.add(null); // 占位，保持索引
                    continue;
                }
            }
            queueIds.add(itemId);
            if (songId.equals(itemId)) {
                currentIndex = i;
            }
        }
        
        // 3️ 边界检查
        if (currentIndex == -1 || currentIndex == targetIndex) {
            return false;
        }
        if (targetIndex < 0 || targetIndex >= queueIds.size()) {
            return false;
        }
        
        // 4️⃣ 在内存中直接调整顺序
        queueIds.remove(songId);              // 从原位置删除
        queueIds.add(targetIndex, songId);    // 插入到新位置
        
        // 5️⃣ 直接覆盖 Redis 数据
        redisTemplate.delete(key);
        for (Long id : queueIds) {
            if (id != null) {
                redisTemplate.opsForList().rightPush(key, id);
            }
        }
        redisTemplate.expire(key, QUEUE_EXPIRE_TIME, TimeUnit.HOURS);
        
        return true;
    }
}