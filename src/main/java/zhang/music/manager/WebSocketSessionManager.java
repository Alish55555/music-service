package zhang.music.manager;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 会话管理器
 * 管理用户与 WebSocket 会话的映射关系
 */
@Component
public class WebSocketSessionManager {
    
    // userId -> 会话ID列表（支持多端登录）
    private final Map<Integer, Set<String>> userSessions = new ConcurrentHashMap<>();
    // 会话ID -> userId 的反向映射
    private final Map<String, Integer> sessionToUser = new ConcurrentHashMap<>();
    
    /**
     * 添加会话
     */
    public void addSession(Integer userId, String sessionId) {
        userSessions.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(sessionId);
        sessionToUser.put(sessionId, userId);
        System.out.println("✅ 用户 " + userId + " 上线，当前会话数：" + userSessions.get(userId).size());
    }
    
    /**
     * 移除会话
     */
    public void removeSession(String sessionId) {
        Integer userId = sessionToUser.remove(sessionId);
        if (userId != null) {
            Set<String> sessions = userSessions.get(userId);
            if (sessions != null) {
                sessions.remove(sessionId);
                if (sessions.isEmpty()) {
                    userSessions.remove(userId);
                    System.out.println("❌ 用户 " + userId + " 已完全离线");
                } else {
                    System.out.println("⚠️ 用户 " + userId + " 的一个会话断开，剩余会话数：" + sessions.size());
                }
            }
        }
    }
    
    /**
     * 检查用户是否在线
     */
    public boolean isOnline(Integer userId) {
        return userSessions.containsKey(userId) && !userSessions.get(userId).isEmpty();
    }
    
    /**
     * 获取用户的所有会话ID
     */
    public Set<String> getUserSessions(Integer userId) {
        return userSessions.getOrDefault(userId, Collections.emptySet());
    }
    
    /**
     * 获取所有在线用户列表
     */
    public Set<Integer> getOnlineUsers() {
        return Collections.unmodifiableSet(userSessions.keySet());
    }
    
    /**
     * 获取在线用户数量
     */
    public int getOnlineUserCount() {
        return userSessions.size();
    }
}
