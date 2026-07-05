package zhang.music.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import zhang.music.manager.WebSocketSessionManager;
import zhang.music.service.impl.OfflineMessageServiceImpl;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * WebSocket 事件监听器
 * 监听 WebSocket 连接和断开事件
 */
@Component
@Slf4j
public class WebSocketEventListener {
    
    @Autowired
    private WebSocketSessionManager sessionManager;
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired
    private OfflineMessageServiceImpl offlineMessageService;

    /**
     * 处理 WebSocket 连接事件
     */
    @EventListener
    public void handleWebSocketConnectListener(SessionConnectedEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        
        // 从 simpConnectMessage 中获取 SessionAttributes
        Message<?> connectMessage = (Message<?>) headerAccessor.getHeader("simpConnectMessage");
        if (connectMessage == null) {
            log.warn("无法获取连接消息头");
            return;
        }
        
        StompHeaderAccessor connectHeaderAccessor = StompHeaderAccessor.wrap(connectMessage);
        
        // 从 SessionAttributes 中获取 userId（WebSocketHandshakeInterceptor 已设置）
        Object userIdObj = connectHeaderAccessor.getSessionAttributes().get("userId");
        Integer userId = userIdObj instanceof Integer ? (Integer) userIdObj : null;
        String sessionId = headerAccessor.getSessionId();
        
        System.out.println("🔍 连接事件触发 - userId: " + userId + ", sessionId: " + sessionId);
        
        if (userId != null && sessionId != null) {
            // 添加在线用户到会话管理器
            sessionManager.addSession(userId, sessionId);
            System.out.println("✅ 用户 " + userId + " 上线，sessionId: " + sessionId);
            
            // 发送连接成功消息给客户端
            messagingTemplate.convertAndSendToUser(
                userId.toString(),
                "/queue/status",
                Map.of("status", "connected", "message", "连接成功")
            );
            
            // 用户上线，推送离线消息（延迟1秒确保WebSocket完全建立）
            new Thread(() -> {
                try {
                    Thread.sleep(1000);
                    offlineMessageService.pushOfflineMessages(userId);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("推送离线消息时被中断: " + e.getMessage());
                }
            }).start();
        }
    }
    
    /**
     * 处理 WebSocket 断开事件
     */
    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        if (sessionId != null) {
            sessionManager.removeSession(sessionId);
            log.info("WebSocket 会话断开，会话ID: {}", sessionId);
        }
    }
}
