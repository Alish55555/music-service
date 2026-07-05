package zhang.music.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import zhang.music.context.BaseContext;
import zhang.music.mapper.ArtistMapper;
import zhang.music.mapper.CategoryMapper;
import zhang.music.mapper.PlayRecordMapper;
import zhang.music.mapper.SongMapper;
import zhang.music.pojo.po.*;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.PlayRecordService;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 播放记录服务实现类（用户端）
 * 采用 Redis 缓存 + 定时同步策略，支持高并发场景
 */
@Service
@Slf4j
public class PlayRecordServiceImpl extends ServiceImpl<PlayRecordMapper, PlayRecord> implements PlayRecordService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    @Autowired
    private SongMapper songMapper;
    
    @Autowired
    private CategoryMapper categoryMapper;
    
    @Autowired
    private ArtistMapper artistMapper;

    // Redis Key 前缀
    private static final String PLAY_RECORD_PREFIX = "user:playrecord:";  // ZSet: 存储歌曲ID和播放时间戳

    /**
     * 添加歌曲到播放记录
     * @param songId 歌曲ID
     */
    @Override
    public void addPlayRecord(Integer songId) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 检查歌曲是否存在且已上架
        Song song = songMapper.selectById(songId);
        if (song == null) {
            throw new RuntimeException("歌曲不存在");
        }
        if (song.getStatus() != 1) {
            throw new RuntimeException("歌曲已下架");
        }
        
        // 写入 Redis ZSet，score 为时间戳（毫秒）
        String redisKey = PLAY_RECORD_PREFIX + userId;
        long timestamp = System.currentTimeMillis();
        redisTemplate.opsForZSet().add(redisKey, songId.toString(), timestamp);
        
        // 设置过期时间：30天
        redisTemplate.expire(redisKey, 30, TimeUnit.DAYS);
        
        log.info("添加播放记录到Redis：userId={}, songId={}", userId, songId);
    }

    /**
     * 查询当前用户的最近播放歌曲列表
     * @return 歌曲列表（按播放时间倒序）
     */
    @Override
    public List<SongVO> getMyRecentSongs() {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 从 Redis ZSet 中获取所有歌曲ID及对应的分数（时间戳）
        String redisKey = PLAY_RECORD_PREFIX + userId;
        Set<org.springframework.data.redis.core.ZSetOperations.TypedTuple<Object>> typedTuples = 
            redisTemplate.opsForZSet().reverseRangeWithScores(redisKey, 0, -1);
        
        if (typedTuples == null || typedTuples.isEmpty()) {
            return new ArrayList<>();
        }
        
        // 构建歌曲ID到播放时间的映射
        java.util.Map<Integer, Long> songIdToTimestampMap = new java.util.HashMap<>();
        List<Integer> songIds = new ArrayList<>();
        for (org.springframework.data.redis.core.ZSetOperations.TypedTuple<Object> tuple : typedTuples) {
            Integer songId = Integer.parseInt(tuple.getValue().toString());
            Double score = tuple.getScore();
            if (score != null) {
                songIdToTimestampMap.put(songId, score.longValue());
                songIds.add(songId);
            }
        }
        
        // 批量查询歌曲信息（只查询已上架的歌曲）
        List<SongVO> records = new ArrayList<>();
        if (!songIds.isEmpty()) {
            LambdaQueryWrapper<Song> songWrapper = new LambdaQueryWrapper<>();
            songWrapper.in(Song::getId, songIds)
                       .eq(Song::getStatus, 1);
            List<Song> songs = songMapper.selectList(songWrapper);
            
            // 按照播放记录的顺序排序
            for (Integer songId : songIds) {
                Song song = songs.stream()
                        .filter(s -> s.getId().equals(songId))
                        .findFirst()
                        .orElse(null);
                
                if (song != null) {
                    SongVO songVO = BeanUtil.copyProperties(song, SongVO.class);
                    
                    // 查询分类名称
                    if (song.getCategoryId() != null) {
                        Category category = categoryMapper.selectById(song.getCategoryId());
                        if (category != null) {
                            songVO.setCategoryName(category.getName());
                        }
                    }
                    
                    // 查询歌手名称
                    if (song.getArtistId() != null) {
                        Artist artist = artistMapper.selectById(song.getArtistId());
                        if (artist != null) {
                            songVO.setArtistName(artist.getName());
                        }
                    }
                    
                    // 设置播放时间
                    Long timestamp = songIdToTimestampMap.get(songId);
                    if (timestamp != null) {
                        songVO.setPlayTime(java.time.LocalDateTime.ofInstant(
                            java.time.Instant.ofEpochMilli(timestamp),
                            java.time.ZoneId.systemDefault()
                        ));
                    }
                    
                    records.add(songVO);
                }
            }
        }
        
        log.info("查询最近播放：userId={}, 歌曲数量={}", userId, records.size());
        return records;
    }

    /**
     * 删除指定歌曲的播放记录
     * @param songId 歌曲ID
     */
    @Override
    public void deleteRecentSong(Integer songId) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 1. 删除数据库中的记录
        LambdaQueryWrapper<PlayRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlayRecord::getUserId, userId)
               .eq(PlayRecord::getSongId, songId);
        this.remove(wrapper);
        
        // 2. 删除 Redis 中的记录
        String redisKey = PLAY_RECORD_PREFIX + userId;
        redisTemplate.opsForZSet().remove(redisKey, songId.toString());
        
        log.info("删除播放记录：userId={}, songId={}", userId, songId);
    }

    /**
     * 清空当前用户的所有播放记录
     */
    @Override
    public void clearAllRecentSongs() {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 1. 删除数据库中该用户的所有播放记录
        LambdaQueryWrapper<PlayRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlayRecord::getUserId, userId);
        this.remove(wrapper);
        
        // 2. 删除 Redis 中的整个 ZSet
        String redisKey = PLAY_RECORD_PREFIX + userId;
        redisTemplate.delete(redisKey);
        
        log.info("清空播放记录：userId={}", userId);
    }
}
