package zhang.music.task;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import zhang.music.mapper.CommentLikeMapper;
import zhang.music.mapper.CommentMapper;
import zhang.music.pojo.po.Comment;
import zhang.music.pojo.po.CommentLike;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 点赞数据同步定时任务
 * 定期将 Redis 中的点赞数据批量同步到数据库
 */
@Slf4j
@Component
public class CommentLikeSyncTask {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private CommentLikeMapper commentLikeMapper;

    // Redis Key 前缀
    private static final String LIKE_SET_PREFIX = "user:comment:like:";
    private static final String LIKE_COUNT_PREFIX = "user:comment:likeCount:";

    /**
     * 定时任务：批量同步点赞数据到数据库
     * 每一分钟执行一次（上次执行完成后等待300秒）
     */
    @Scheduled(fixedDelay = 10000)
    @Transactional(rollbackFor = Exception.class)
    public void syncLikesToDatabase() {
        log.info("========== 点赞数据同步任务开始执行 ==========");
        long startTime = System.currentTimeMillis();
        
        try {
            // 1. 扫描所有有点赞数据的评论 ID
            Set<String> allKeys = redisTemplate.keys(LIKE_SET_PREFIX + "*");
            
            // 过滤掉非点赞集合的 key（如 comment:likeCount:*）
            Set<String> keys = allKeys.stream()
                .filter(key -> {
                    String suffix = key.substring(LIKE_SET_PREFIX.length());
                    // 只保留纯数字的 key（评论ID）
                    return suffix.matches("\\d+");
                })
                .collect(Collectors.toSet());

            // 2. 提取 Redis 中所有评论 ID
            List<Integer> redisCommentIds = keys.stream()
                .map(key -> {
                    String commentIdStr = key.substring(LIKE_SET_PREFIX.length());
                    try {
                        return Integer.parseInt(commentIdStr);
                    } catch (NumberFormatException e) {
                        log.warn("无效的评论ID格式: {}", commentIdStr);
                        return null;
                    }
                })
                .filter(id -> id != null)
                .collect(Collectors.toList());

            // 3. 批量查询数据库中所有有点赞记录的评论 ID
            List<CommentLike> allDbLikes = commentLikeMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CommentLike>()
                    .select(CommentLike::getCommentId)
                    .groupBy(CommentLike::getCommentId)
            );
            Set<Integer> dbCommentIds = allDbLikes.stream()
                .map(CommentLike::getCommentId)
                .collect(Collectors.toSet());

            // 4. 合并所有需要处理的评论 ID（Redis + DB）
            Set<Integer> allCommentIds = new HashSet<>();
            if (redisCommentIds != null) {
                allCommentIds.addAll(redisCommentIds);
            }
            allCommentIds.addAll(dbCommentIds);

            if (allCommentIds.isEmpty()) {
                log.info("Redis 和数据库中都没有点赞数据，跳过同步");
                return;
            }

            log.info("需要同步的评论总数: {}", allCommentIds.size());
            
            int processedCount = 0;
            int updatedCount = 0;
                        
            // 5. 逐个处理每个评论的数据
            for (Integer commentId : allCommentIds) {
                boolean inRedis = redisCommentIds != null && redisCommentIds.contains(commentId);
                boolean inDb = dbCommentIds.contains(commentId);
            
                String likeCountKey = LIKE_COUNT_PREFIX + commentId;
                String likeSetKey = LIKE_SET_PREFIX + commentId;
            
                if (inRedis) {
                    // ========== 场景1 & 2：需要同步到 DB ==========
                    // 场景1：只在 Redis（inDb=false）→ 插入所有点赞记录
                    // 场景2：两者都有（inDb=true）→ 对比差异，增删用户
                                
                    // 获取 Redis 中的点赞数据
                    Set<Integer> redisUserIds = new HashSet<>();
                    int redisLikeCount = 0;
                                
                    // 获取 Redis 中的点赞用户列表
                    Set<Object> userIds = redisTemplate.opsForSet().members(likeSetKey);
                    if (userIds != null && !userIds.isEmpty()) {
                        for (Object userIdObj : userIds) {
                            Integer userId;
                            try {
                                if (userIdObj instanceof Number) {
                                    userId = ((Number) userIdObj).intValue();
                                } else if (userIdObj instanceof String) {
                                    userId = Integer.parseInt((String) userIdObj);
                                } else {
                                    log.warn("评论 {} 的用户ID类型不支持: {}", commentId, userIdObj.getClass().getName());
                                    continue;
                                }
                                redisUserIds.add(userId);
                            } catch (NumberFormatException e) {
                                log.warn("评论 {} 的用户ID格式错误: {}", commentId, userIdObj);
                            }
                        }
                    }
                                
                    // 获取 Redis 中的点赞数
                    Object countObj = redisTemplate.opsForValue().get(likeCountKey);
                    if (countObj != null) {
                        try {
                            if (countObj instanceof Number) {
                                redisLikeCount = ((Number) countObj).intValue();
                            } else if (countObj instanceof String) {
                                redisLikeCount = Integer.parseInt((String) countObj);
                            } else {
                                redisLikeCount = Integer.parseInt(countObj.toString());
                            }
                        } catch (NumberFormatException e) {
                            log.error("评论 {} 的点赞数格式错误: {}", commentId, countObj, e);
                        }
                    }
            
                    // 获取数据库中的点赞用户
                    List<CommentLike> dbLikes = commentLikeMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CommentLike>()
                            .eq(CommentLike::getCommentId, commentId)
                    );
                    Set<Integer> dbUserIds = dbLikes.stream()
                        .map(CommentLike::getUserId)
                        .collect(Collectors.toSet());
            
                    // 对比并找出差异
                    List<Integer> newUserIdList = new ArrayList<>();  // 需要插入的新点赞用户
                    List<Integer> cancelledUserIdList = new ArrayList<>();  // 需要删除的已取消点赞用户
                                
                    // 找出新增的用户（在 Redis 中但不在数据库中）
                    for (Integer userId : redisUserIds) {
                        if (!dbUserIds.contains(userId)) {
                            newUserIdList.add(userId);
                        }
                    }
                                
                    // 找出取消的用户（在数据库中但不在 Redis 中）
                    for (Integer userId : dbUserIds) {
                        if (!redisUserIds.contains(userId)) {
                            cancelledUserIdList.add(userId);
                        }
                    }
            
                    // 批量处理点赞记录变更
                    boolean hasChanges = false;
                    int insertedCount = 0;
                    int deletedCount = 0;
                                
                    // 批量插入新用户的点赞记录
                    if (!newUserIdList.isEmpty()) {
                        log.info("评论 {} 有 {} 个新点赞用户需要同步", commentId, newUserIdList.size());
                                    
                        List<CommentLike> likeList = newUserIdList.stream()
                            .map(userId -> {
                                CommentLike like = new CommentLike();
                                like.setCommentId(commentId);
                                like.setUserId(userId);
                                return like;
                            })
                            .collect(Collectors.toList());
            
                        try {
                            commentLikeMapper.batchInsertIgnore(likeList);
                            insertedCount = newUserIdList.size();
                            hasChanges = true;
                            log.info("成功插入评论 {} 的 {} 条点赞记录", commentId, insertedCount);
                        } catch (Exception e) {
                            log.error("批量插入点赞记录失败：commentId={}", commentId, e);
                        }
                    }
                                
                    // 批量删除已取消的点赞记录
                    if (!cancelledUserIdList.isEmpty()) {
                        log.info("评论 {} 有 {} 个用户取消了点赞需要同步", commentId, cancelledUserIdList.size());
                                    
                        try {
                            int deleteCount = commentLikeMapper.batchDeleteByCommentAndUsers(commentId, cancelledUserIdList);
                            deletedCount = deleteCount;
                            hasChanges = true;
                            log.info("成功删除评论 {} 的 {} 条点赞记录", commentId, deletedCount);
                        } catch (Exception e) {
                            log.error("批量删除点赞记录失败：commentId={}", commentId, e);
                        }
                    }
            
                    // 更新评论的点赞数（以 Redis 为准）
                    Comment comment = commentMapper.selectById(commentId);
                    if (comment != null) {
                        int dbLikeCount = comment.getLikeCount() != null ? comment.getLikeCount() : 0;
                        if (redisLikeCount != dbLikeCount) {
                            log.info("评论 {} 点赞数不一致 - Redis: {}, DB: {}，准备更新", commentId, redisLikeCount, dbLikeCount);
                            comment.setLikeCount(redisLikeCount);
                            commentMapper.updateById(comment);
                            hasChanges = true;
                            updatedCount++;
                        }
                    }
                                
                    // 统计处理结果
                    if (hasChanges) {
                        processedCount++;
                        log.info("评论 {} 同步完成 | 插入: {} | 删除: {} | 最终点赞数: {}", 
                                commentId, insertedCount, deletedCount, redisLikeCount);
                    }
                                
                } else {
                    // ========== 场景3：只在 DB → 清理脏数据 ==========
                    log.info("评论 {} 在 Redis 中不存在，但 DB 中有点赞记录，准备清理", commentId);
                                    
                    try {
                        // 1. 删除该评论的所有点赞记录
                        int deleteCount = commentLikeMapper.delete(
                            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CommentLike>()
                                .eq(CommentLike::getCommentId, commentId)
                        );
                                        
                        // 2. 删除 Redis 中的点赞数缓存
                        redisTemplate.delete(likeCountKey);
                                        
                        // 3. 更新评论表的点赞数为 0
                        Comment comment = commentMapper.selectById(commentId);
                        if (comment != null && comment.getLikeCount() != null && comment.getLikeCount() > 0) {
                            comment.setLikeCount(0);
                            commentMapper.updateById(comment);
                            log.info("已将评论 {} 的点赞数清零", commentId);
                        }
                                        
                        if (deleteCount > 0) {
                            log.info("已清理评论 {} 的 {} 条脏数据", commentId, deleteCount);
                            processedCount++;
                        }
                    } catch (Exception e) {
                        log.error("清理评论 {} 的脏数据失败", commentId, e);
                    }
                }
            }
            
            long endTime = System.currentTimeMillis();
            log.info("========== 数据同步任务执行完成 | 处理评论数: {} | 更新点赞数: {} | 耗时: {}ms ==========",
                    processedCount, updatedCount, (endTime - startTime));

        } catch (Exception e) {
            log.error("点赞数据同步任务执行异常", e);
        }
    }
}
