package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import zhang.music.context.BaseContext;
import zhang.music.pojo.dto.ChatMessageDTO;
import zhang.music.pojo.vo.ConversationVO;
import zhang.music.pojo.vo.MessageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.service.ConversationService;
import zhang.music.service.MessageService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 聊天控制器
 * 处理 WebSocket 消息和 HTTP 请求
 */
@Tag(name = "聊天管理")
@Controller
@RequestMapping("/user/chat")
@Slf4j
public class ChatController {
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired
    private MessageService messageService;
    
    @Autowired
    private ConversationService conversationService;
    
    /**
     * HTTP: 发送私聊消息（智能路由：在线用户直接推送，离线用户走Kafka）
     */
    @PostMapping("/send")
    @ResponseBody
    @Operation(summary = "发送私聊消息")
    public void sendPrivateMessage(@RequestBody ChatMessageDTO chatDTO) {
        Integer senderId = BaseContext.getCurrentId();
        Integer receiverId = chatDTO.getReceiverId();
        String content = chatDTO.getContent();
        
        log.info("用户 {} 发送消息给用户 {}: {}", senderId, receiverId, content);
        
        // 智能路由：在线用户直接推送，离线用户走Kafka
        messageService.sendMessage(senderId, receiverId, content);
        
        log.info("消息处理完成");
    }
    
    /**
     * HTTP: 获取用户的会话列表
     */
    @GetMapping("/conversations")
    @ResponseBody
    @Operation(summary = "获取会话列表")
    public Result<List<ConversationVO>> getConversations() {
        Integer userId = BaseContext.getCurrentId();
        List<ConversationVO> conversations = conversationService.getUserConversations(userId);
        return Result.success(conversations);
    }
    
    /**
     * HTTP: 获取会话的消息列表
     */
    @GetMapping("/messages/{conversationId}")
    @ResponseBody
    @Operation(summary = "获取会话消息列表")
    public Result<List<MessageVO>> getMessages(
            @PathVariable Integer conversationId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "50") Integer pageSize) {
        Integer userId = BaseContext.getCurrentId();
        List<MessageVO> messages = messageService.getConversationMessages(conversationId, userId, pageNum, pageSize);
        return Result.success(messages);
    }
    
    /**
     * HTTP: 标记消息为已读
     */
    @PostMapping("/read/{conversationId}")
    @ResponseBody
    @Operation(summary = "标记消息为已读")
    public Result<Void> markAsRead(@PathVariable Integer conversationId) {
        Integer userId = BaseContext.getCurrentId();
        messageService.markMessagesAsRead(conversationId, userId);
        return Result.success();
    }
}
