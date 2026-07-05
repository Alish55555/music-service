package zhang.music.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import zhang.music.context.BaseContext;
import zhang.music.mapper.CommentLikeMapper;
import zhang.music.mapper.CommentMapper;
import zhang.music.pojo.po.Comment;
import zhang.music.pojo.po.CommentLike;
import zhang.music.service.CommentLikeService;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * 评论点赞服务实现类
 * 采用 Redis + 异步批量写入数据库方案，优化高并发性能
 */
@Service
public class CommentLikeServiceImpl extends ServiceImpl<CommentLikeMapper, CommentLike> implements CommentLikeService {

    @Autowired
    private CommentMapper commentMapper;
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    // Redis Key 前缀
    private static final String LIKE_SET_PREFIX = "user:comment:like:";  // Set: 存储点赞用户ID
    private static final String LIKE_COUNT_PREFIX = "user:comment:likeCount:";  // String: 存储点赞数
    private static final String LIKE_LOCK_PREFIX = "lock:user:comment:like:";  // 分布式锁
    
    // Lua 脚本：原子性地添加点赞（幂等性：已点赞则不重复增加）
    private static final String LIKE_ADD_SCRIPT = 
        "local exists = redis.call('SISMEMBER', KEYS[1], ARGV[1]) " +
        "if exists == 1 then " +
        "return 0 " +  // 已点赞，返回0
        "end " +
        "redis.call('SADD', KEYS[1], ARGV[1]) " +
        "redis.call('INCR', KEYS[2]) " +
        "redis.call('EXPIRE', KEYS[1], 2592000) " +  // 30天
        "redis.call('EXPIRE', KEYS[2], 2592000) " +   // 30天
        "return 1";  // 成功添加，返回1
    
    // Lua 脚本：原子性地取消点赞
    private static final String LIKE_REMOVE_SCRIPT = 
        "if redis.call('SISMEMBER', KEYS[1], ARGV[1]) == 1 then " +
        "redis.call('SREM', KEYS[1], ARGV[1]) " +
        "redis.call('DECR', KEYS[2]) " +
        "return 1 " +
        "else " +
        "return 0 " +
        "end";
    
    // 初始化 Redis 脚本
    private final DefaultRedisScript<Long> addLikeScript = new DefaultRedisScript<>(LIKE_ADD_SCRIPT, Long.class);
    private final DefaultRedisScript<Long> removeLikeScript = new DefaultRedisScript<>(LIKE_REMOVE_SCRIPT, Long.class);

    /**
     * 点赞/取消点赞
     * 优化方案：先写 Redis，定时任务批量同步到数据库
     * @param commentId 评论ID
     * @param action 操作类型：0-取消点赞，1-点赞
     */
    @Override
    public void toggleLike(Integer commentId, Integer action) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 验证 action 参数
        if (action == null || (action != 0 && action != 1)) {
            throw new RuntimeException("无效的操作类型，只能为 0（取消点赞）或 1（点赞）");
        }

        // 使用分布式锁防止同一用户并发点击
        String lockKey = LIKE_LOCK_PREFIX + commentId + ":" + userId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 3, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(locked)) {
            throw new RuntimeException("请勿重复点击");
        }

        try {
            String likeSetKey = LIKE_SET_PREFIX + commentId;
            String likeCountKey = LIKE_COUNT_PREFIX + commentId;
            
            if (action == 0) {
                // 取消点赞：使用 Lua 脚本保证原子性
                Long result = redisTemplate.execute(
                    removeLikeScript,
                    Arrays.asList(likeSetKey, likeCountKey),
                    userId.toString()
                );
            } else {
                // 点赞：使用 Lua 脚本保证原子性和幂等性
                Long result = redisTemplate.execute(
                    addLikeScript,
                    Arrays.asList(likeSetKey, likeCountKey),
                    userId.toString()
                );
            }
        } finally {
            // 释放分布式锁
            redisTemplate.delete(lockKey);
        }
    }

    /**
     * 查询用户是否已点赞指定评论
     * 优先从 Redis 查询，降级到数据库
     * @param commentId 评论ID
     * @param userId 用户ID
     * @return 点赞记录，不存在返回 null
     */
    @Override
    public CommentLike getExistingLike(Integer commentId, Integer userId) {
        // 先从 Redis 查询
        String likeSetKey = LIKE_SET_PREFIX + commentId;
        Boolean isLiked = redisTemplate.opsForSet().isMember(likeSetKey, userId);
        
        if (Boolean.TRUE.equals(isLiked)) {
            // Redis 中存在，构造一个虚拟对象返回
            CommentLike virtualLike = new CommentLike();
            virtualLike.setCommentId(commentId);
            virtualLike.setUserId(userId);
            return virtualLike;
        }
        
        // Redis 中不存在，查询数据库（兼容旧数据）
        LambdaQueryWrapper<CommentLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentLike::getCommentId, commentId)
               .eq(CommentLike::getUserId, userId);
        CommentLike dbLike = baseMapper.selectOne(wrapper);
        
        // 如果数据库中有但 Redis 中没有，说明是旧数据，同步到 Redis
        if (dbLike != null) {
            redisTemplate.opsForSet().add(likeSetKey, userId);
        }
        
        return dbLike;
    }
}
