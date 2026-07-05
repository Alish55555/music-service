package zhang.music.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import zhang.music.interceptor.WebSocketHandshakeInterceptor;


/**
 * WebSocket 配置类
 */
@Configuration
@EnableWebSocketMessageBroker
@Slf4j
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    
    @Autowired
    private WebSocketHandshakeInterceptor handshakeInterceptor;
    
    /**
     * 配置客户端入站通道拦截器
     * 用于从 STOMP CONNECT 帧中提取 userId 并设置为 Principal
     */
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                
                if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
                    // 从 SessionAttributes 中获取 userId（握手拦截器已设置）
                    Object userIdObj = accessor.getSessionAttributes().get("userId");
                    Integer userId = userIdObj instanceof Integer ? (Integer) userIdObj : null;
                    
                    if (userId != null) {
                        // ⭐ 关键步骤：在 CONNECT 帧处理时设置 Principal
                        accessor.setUser(() -> userId.toString());
                        log.info("✅ STOMP CONNECT: 用户 {} 已绑定 Principal", userId);
                    } else {
                        log.warn("⚠️ STOMP CONNECT: 未找到 userId");
                    }
                }
                
                return message;
            }
        });
    }
    
    /**
     * 配置消息代理
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // 启用简单消息代理，用于向客户端发送消息
        registry.enableSimpleBroker("/topic", "/queue");
        // 设置应用程序目的地前缀
        registry.setApplicationDestinationPrefixes("/app");
        // 设置用户专属消息前缀
        registry.setUserDestinationPrefix("/user");
    }
    
    /**
     * 注册 STOMP 端点
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 注册 WebSocket 端点，允许跨域
        registry.addEndpoint("/ws/chat")
                .addInterceptors(handshakeInterceptor) // 注册握手拦截器
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }

}
