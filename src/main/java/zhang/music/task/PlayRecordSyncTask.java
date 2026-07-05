package zhang.music.task;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import zhang.music.mapper.PlayRecordMapper;
import zhang.music.pojo.po.PlayRecord;
import zhang.music.service.PlayRecordService;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * 播放记录数据同步定时任务
 * 定期将 Redis 中的播放记录批量同步到数据库
 */
@Slf4j
@Component
public class PlayRecordSyncTask {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private PlayRecordMapper playRecordMapper;
    
    @Autowired
    private PlayRecordService playRecordService;

    // Redis Key 前缀
    private static final String PLAY_RECORD_PREFIX = "user:playrecord:";

    /**
     * 定时任务：批量同步播放记录到数据库（仅处理新增和更新）
     * 每分钟执行一次（上次执行完成后等待300秒）
     * 
     * 注意：删除操作由Controller直接同步删除数据库和Redis，不走定时任务
     */
    @Scheduled(fixedDelay = 600000)
    @Transactional(rollbackFor = Exception.class)
    public void syncPlayRecordsToDatabase() {
        log.info("========== 播放记录同步任务开始执行 ==========");
        long startTime = System.currentTimeMillis();
        
        try {
            // 1. 扫描所有有播放记录的 Redis Key
            Set<String> keys = redisTemplate.keys(PLAY_RECORD_PREFIX + "*");
            
            if (keys == null || keys.isEmpty()) {
                log.info("Redis 中没有播放记录数据，跳过同步");
                return;
            }

            log.info("需要同步的用户数: {}", keys.size());
            
            int insertedRecords = 0;
            int updatedRecords = 0;
            
            // 2. 收集所有 Redis 中的播放记录
            List<PlayRecord> allRedisRecords = new ArrayList<>();
            Map<String, Integer> userIdMap = new HashMap<>(); // key -> userId
            
            for (String key : keys) {
                try {
                    // 提取用户ID
                    String userIdStr = key.substring(PLAY_RECORD_PREFIX.length());
                    Integer userId;
                    try {
                        userId = Integer.parseInt(userIdStr);
                    } catch (NumberFormatException e) {
                        log.warn("无效的用户ID格式: {}", userIdStr);
                        continue;
                    }
                    
                    userIdMap.put(key, userId);
                    
                    // 获取该用户的所有播放记录（按时间倒序）
                    Set<org.springframework.data.redis.core.ZSetOperations.TypedTuple<Object>> songIdObjs = 
                        redisTemplate.opsForZSet().reverseRangeWithScores(key, 0, -1);
                    
                    if (songIdObjs == null || songIdObjs.isEmpty()) {
                        continue;
                    }
                    
                    // 转换为 PlayRecord 对象
                    for (org.springframework.data.redis.core.ZSetOperations.TypedTuple<Object> tuple : songIdObjs) {
                        Object value = tuple.getValue();
                        Double score = tuple.getScore();
                        
                        if (value == null || score == null) {
                            continue;
                        }
                        
                        String songIdStr = value.toString();
                        Integer songId;
                        try {
                            songId = Integer.parseInt(songIdStr);
                        } catch (NumberFormatException e) {
                            log.warn("无效的歌曲ID格式: {}", songIdStr);
                            continue;
                        }
                        
                        // 转换时间戳为 LocalDateTime
                        LocalDateTime playTime = LocalDateTime.ofInstant(
                            Instant.ofEpochMilli(score.longValue()),
                            ZoneId.systemDefault()
                        );
                        
                        PlayRecord record = new PlayRecord();
                        record.setUserId(userId);
                        record.setSongId(songId);
                        record.setPlayTime(playTime);
                        allRedisRecords.add(record);
                    }
                    
                } catch (Exception e) {
                    log.error("读取用户 {} 的播放记录失败", key, e);
                }
            }
            
            if (allRedisRecords.isEmpty()) {
                log.info("Redis 中没有有效的播放记录数据，跳过同步");
                return;
            }
            
            log.info("Redis 中共有 {} 条播放记录待同步", allRedisRecords.size());
            
            // 3. 一次性查询数据库中所有相关的播放记录
            // 提取所有唯一的 (userId, songId) 组合
            Set<Integer> userIds = userIdMap.values().stream().collect(java.util.stream.Collectors.toSet());
            
            List<PlayRecord> allDbRecords = playRecordMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PlayRecord>()
                    .in(PlayRecord::getUserId, userIds)
            );
            
            log.info("数据库中共有 {} 条相关播放记录", allDbRecords.size());
            
            // 4. 构建数据库记录的 Map: userId_songId -> PlayRecord
            Map<String, PlayRecord> dbRecordMap = new HashMap<>();
            for (PlayRecord record : allDbRecords) {
                String compositeKey = record.getUserId() + "_" + record.getSongId();
                dbRecordMap.put(compositeKey, record);
            }
            
            // 5. 对比 Redis 和数据库，分类为新增和更新
            List<PlayRecord> toInsert = new ArrayList<>();
            List<PlayRecord> toUpdate = new ArrayList<>();
            
            for (PlayRecord redisRecord : allRedisRecords) {
                String compositeKey = redisRecord.getUserId() + "_" + redisRecord.getSongId();
                
                if (dbRecordMap.containsKey(compositeKey)) {
                    // 记录已存在，检查是否需要更新
                    PlayRecord dbRecord = dbRecordMap.get(compositeKey);
                    if (!dbRecord.getPlayTime().equals(redisRecord.getPlayTime())) {
                        dbRecord.setPlayTime(redisRecord.getPlayTime());
                        toUpdate.add(dbRecord);
                    }
                } else {
                    // 记录不存在，准备插入
                    toInsert.add(redisRecord);
                }
            }
            
            // 6. 批量插入新记录
            if (!toInsert.isEmpty()) {
                playRecordService.saveBatch(toInsert);
                insertedRecords = toInsert.size();
                log.info("批量插入 {} 条播放记录", insertedRecords);
            }
            
            // 7. 批量更新已有记录
            if (!toUpdate.isEmpty()) {
                playRecordService.updateBatchById(toUpdate);
                updatedRecords = toUpdate.size();
                log.info("批量更新 {} 条播放记录", updatedRecords);
            }
            
            long endTime = System.currentTimeMillis();
            log.info("========== 播放记录同步任务执行完成 | 新增记录: {} | 更新记录: {} | 耗时: {}ms ==========",
                    insertedRecords, updatedRecords, (endTime - startTime));

        } catch (Exception e) {
            log.error("播放记录数据同步任务执行异常", e);
        }
    }
}
