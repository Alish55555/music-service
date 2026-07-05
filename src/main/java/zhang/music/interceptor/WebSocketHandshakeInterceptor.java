package zhang.music.interceptor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import zhang.music.util.JwtUtil;

import java.util.Map;

/**
 * WebSocket 握手拦截器
 * 从 URL 参数中提取 token 并验证，将 userId 存入 attributes
 */
@Component
@Slf4j
public class WebSocketHandshakeInterceptor implements HandshakeInterceptor {
    
    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        // 从 URL 参数中获取 token
        String query = request.getURI().getQuery();
        if (query != null && query.contains("token=")) {
            String token = query.split("token=")[1].split("&")[0];
            
            try {
                // 验证 token 并获取 userId
                Integer userId = JwtUtil.getUserIdFromToken(token);
                if (userId != null) {
                    attributes.put("userId", userId);
                    log.info("WebSocket 握手成功，用户ID: {}", userId);
                    return true;
                }
            } catch (Exception e) {
                log.error("Token 验证失败: {}", e.getMessage());
            }
        }
        
        log.warn("WebSocket 握手失败：未提供有效的 token");
        return false;
    }
    
    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // 握手后处理，可以留空
    }
}
