package zhang.music.interceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import zhang.music.context.BaseContext;
import zhang.music.util.JwtUtil;

import java.util.concurrent.TimeUnit;



/**
 * JWT Token 校验拦截器（用户端）
 */
@Component
@Slf4j
public class JwtTokenUserInterceptor implements HandlerInterceptor {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // Token 在请求头中的名称
    private static final String TOKEN_HEADER = "token";
    
    // Token 过期时间（1小时）
    private static final long TOKEN_EXPIRE_TIME = 1;
    private static final TimeUnit TOKEN_EXPIRE_UNIT = TimeUnit.HOURS;
    
    // 最长有效期（7天），防止 Token 永久有效
    private static final long MAX_ACTIVE_TIME = 7;
    private static final TimeUnit MAX_ACTIVE_UNIT = TimeUnit.DAYS;
    
    // Redis Key 前缀
    private static final String TOKEN_KEY_PREFIX = "user:token:";
    private static final String LAST_REFRESH_KEY_PREFIX = "user:token:last_refresh:";

    /**
     * 校验 JWT Token
     *
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @param handler 处理器
     * @return true-放行，false-拦截
     * @throws Exception 异常
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 判断当前拦截到的是 Controller 的方法还是其他资源
        if (!(handler instanceof HandlerMethod)) {
            // 当前拦截到的不是动态方法，直接放行
            return true;
        }

        // 1、从请求头中获取令牌
        String token = request.getHeader(TOKEN_HEADER);

        // 2、校验令牌
        try {
            log.info("JWT 校验：{}", token);
            
            // 使用项目的 JwtUtil 验证 token
            if (!JwtUtil.validateToken(token)) {
                log.warn("Token 无效或已过期");
                response.setStatus(401);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":401,\"msg\":\"Token 无效或已过期\"}");
                return false;
            }
            
            // 3、从 token 中获取用户 ID
            Integer userId = JwtUtil.getUserIdFromToken(token);
            log.info("当前用户 ID：{}", userId);
            
            // 4、刷新 Token 过期时间（实现自动续期）
            refreshToken(userId);
            
            // 5、将用户 ID 存储到 ThreadLocal 中
            BaseContext.setCurrentId(userId);
            
            // 5、通过，放行
            return true;
        } catch (Exception ex) {
            // 6、不通过，响应 401 状态码
            log.error("JWT 校验失败：{}", ex.getMessage());
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"Token 校验失败\"}");
            return false;
        }
    }
    
    /**
     * 刷新 Token 过期时间（实现自动续期）
     * @param userId 用户ID
     */
    private void refreshToken(Integer userId) {
        String tokenKey = TOKEN_KEY_PREFIX + userId;
        String lastRefreshKey = LAST_REFRESH_KEY_PREFIX + userId;
        
        try {
            // 检查 Token 是否存在
            Boolean exists = redisTemplate.hasKey(tokenKey);
            if (Boolean.FALSE.equals(exists)) {
                log.warn("Token 不存在，无法刷新：userId={}", userId);
                return;
            }
            
            // 检查是否超过最长有效期
            Long firstLoginTime = (Long) redisTemplate.opsForValue().get(lastRefreshKey);
            if (firstLoginTime == null) {
                // 首次刷新，记录首次登录时间（不设置 TTL，永久保存）
                redisTemplate.opsForValue().set(lastRefreshKey, System.currentTimeMillis());
                log.info("记录首次登录时间：userId={}", userId);
            } else {
                // 检查是否超过最长有效期
                long currentTime = System.currentTimeMillis();
                long elapsedTime = currentTime - firstLoginTime;
                long maxActiveTimeMillis = MAX_ACTIVE_UNIT.toMillis(MAX_ACTIVE_TIME);
                
                if (elapsedTime > maxActiveTimeMillis) {
                    log.warn("Token 已超过最长有效期，需要重新登录：userId={}, 已使用时长={}天",
                            userId, elapsedTime / (24 * 60 * 60 * 1000));
                    // 删除 Token，强制重新登录
                    redisTemplate.delete(tokenKey);
                    redisTemplate.delete(lastRefreshKey);
                    return;
                }
            }
            
            // 刷新 Token 过期时间
            redisTemplate.expire(tokenKey, TOKEN_EXPIRE_TIME, TOKEN_EXPIRE_UNIT);
            log.debug("Token 续期成功：userId={}, 过期时间={}{}", userId, TOKEN_EXPIRE_TIME, TOKEN_EXPIRE_UNIT);
            
        } catch (Exception e) {
            log.error("Token 续期失败：userId={}, 错误信息={}", userId, e.getMessage());
        }
    }

    /**
     * 请求完成后清理 ThreadLocal，防止线程复用导致数据串用
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        BaseContext.removeCurrentId();
    }
}
