package zhang.music.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 */
@Component
public class JwtUtil {
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    // 从配置文件读取密钥（非静态）
    @Value("${jwt.secret-key}")
    private String secretKey;
    
    // 静态变量存储配置值
    private static String SECRET_KEY;
    private static RedisTemplate<String, Object> REDIS_TEMPLATE;
    
    /**
     * 初始化方法，将实例变量赋值给静态变量
     */
    @PostConstruct
    public void init() {
        SECRET_KEY = this.secretKey;
        REDIS_TEMPLATE = this.redisTemplate;
    }
    
    /**
     * 生成 JWT Token(包含角色)
     * @param userId 用户 ID
     * @param username 用户名
     * @param role 角色:0-普通用户,1-管理员
     * @return JWT Token 字符串
     */
    public static String generateToken(Integer userId, String username, Integer role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("role", role);
        
        // 设置超长过期时间（10年），实际过期由Redis控制
        long expirationTime = 10L * 365 * 24 * 60 * 60 * 1000; // 10年
        
        return Jwts.builder()
                .claims(claims)
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(getSigningKey())
                .compact();
    }
    
    /**
     * 解析 JWT Token
     * @param token JWT Token 字符串
     * @return Claims 对象，包含用户信息
     */
    public static Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
    
    /**
     * 获取签名密钥
     * @return SecretKey 对象
     */
    private static SecretKey getSigningKey() {
        byte[] keyBytes = SECRET_KEY.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }
    
    /**
     * 从 Token 中获取用户 ID
     * @param token JWT Token 字符串
     * @return 用户 ID
     */
    public static Integer getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.get("userId", Integer.class);
    }
    
    /**
     * 从 Token 中获取用户名
     * @param token JWT Token 字符串
     * @return 用户名
     */
    public static String getUsernameFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }
    
    /**
     * 从 Token 中获取角色
     * @param token JWT Token 字符串
     * @return 角色：0-普通用户，1-管理员
     */
    public static Integer getRoleFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.get("role", Integer.class);
    }
    
    /**
     * 验证 Token 是否有效（与 Redis 中的 token 对比）
     * @param token JWT Token 字符串
     * @return true-有效，false-无效或已过期
     */
    public static boolean validateToken(String token) {
        try {
            // 1. 解析 token 获取 userId
            Integer userId = getUserIdFromToken(token);
            if (userId == null) {
                return false;
            }
            
            // 2. 从 Redis 中查询该用户的 token
            String userRedisKey = "user:token:" + userId;
            String adminRedisKey = "admin:token:" + userId;
            
            Object redisUserTokenObj = REDIS_TEMPLATE.opsForValue().get(userRedisKey);
            Object redisAdminTokenObj = REDIS_TEMPLATE.opsForValue().get(adminRedisKey);
            
            String redisUserToken = redisUserTokenObj != null ? redisUserTokenObj.toString() : null;
            String redisAdminToken = redisAdminTokenObj != null ? redisAdminTokenObj.toString() : null;

            // 3. 对比 token 是否一致（普通用户或管理员任一匹配即可）
            if ((redisUserToken != null && redisUserToken.equals(token)) ||
                (redisAdminToken != null && redisAdminToken.equals(token))) {
                return true;
            }
            
            // 4. Redis 中没有找到匹配的 token，说明已过期或被踢出
            return false;
        } catch (Exception e) {
            // token 解析失败或其他异常
            e.printStackTrace();
            return false;
        }
    }
}
