package zhang.music.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import zhang.music.mapper.ConversationMapper;
import zhang.music.mapper.UserProfileMapper;
import zhang.music.pojo.po.Conversation;
import zhang.music.pojo.po.UserProfile;
import zhang.music.pojo.vo.ConversationVO;
import zhang.music.service.ConversationService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 会话服务实现类
 */
@Service
public class ConversationServiceImpl extends ServiceImpl<ConversationMapper, Conversation> implements ConversationService {
    
    @Autowired
    private UserProfileMapper userProfileMapper;
    
    /**
     * 获取或创建会话
     */
    @Override
    public Integer getOrCreateConversation(Integer user1Id, Integer user2Id) {
        // 确保 user1Id < user2Id，保证唯一性
        Integer uid1 = Math.min(user1Id, user2Id);
        Integer uid2 = Math.max(user1Id, user2Id);
        
        // 查询是否已存在会话
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUser1Id, uid1)
               .eq(Conversation::getUser2Id, uid2);
        Conversation conversation = this.getOne(wrapper);
        
        if (conversation != null) {
            return conversation.getId();
        }
        
        // 创建新会话
        conversation = new Conversation();
        conversation.setUser1Id(uid1);
        conversation.setUser2Id(uid2);
        conversation.setStatus(0);
        conversation.setUnreadCountUser1(0);
        conversation.setUnreadCountUser2(0);
        conversation.setCreateTime(LocalDateTime.now());
        
        this.save(conversation);
        return conversation.getId();
    }
    
    /**
     * 获取用户的会话列表
     */
    @Override
    public List<ConversationVO> getUserConversations(Integer userId) {
        // 查询用户参与的所有会话
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUser1Id, userId)
               .or()
               .eq(Conversation::getUser2Id, userId)
               .orderByDesc(Conversation::getLastTime);
        
        List<Conversation> conversations = this.list(wrapper);
        
        // 转换为 VO
        return conversations.stream().map(conv -> {
            ConversationVO vo = new ConversationVO();
            vo.setId(conv.getId());
            vo.setLastMessage(conv.getLastMessage());
            vo.setLastTime(conv.getLastTime());
            vo.setCreateTime(conv.getCreateTime());
            
            // 确定对方用户 ID
            Integer otherUserId = conv.getUser1Id().equals(userId) ? conv.getUser2Id() : conv.getUser1Id();
            vo.setOtherUserId(otherUserId);
            
            // 获取对方用户信息
            UserProfile profile = userProfileMapper.selectById(otherUserId);
            if (profile != null) {
                vo.setOtherUserNickname(profile.getNickname());
                vo.setOtherUserAvatar(profile.getAvatar());
            }
            
            // 设置当前用户的未读数
            vo.setUnreadCount(conv.getUser1Id().equals(userId) ? 
                conv.getUnreadCountUser1() : conv.getUnreadCountUser2());
            
            return vo;
        }).collect(Collectors.toList());
    }
    
    /**
     * 更新会话最后消息
     */
    @Override
    public void updateLastMessage(Integer conversationId, String lastMessage, LocalDateTime lastTime) {
        Conversation conversation = this.getById(conversationId);
        if (conversation != null) {
            conversation.setLastMessage(lastMessage);
            conversation.setLastTime(lastTime);
            this.updateById(conversation);
        }
    }
    
    /**
     * 增加未读消息数
     */
    @Override
    public void incrementUnreadCount(Integer conversationId, Integer userId) {
        Conversation conversation = this.getById(conversationId);
        if (conversation != null) {
            if (conversation.getUser1Id().equals(userId)) {
                conversation.setUnreadCountUser1(conversation.getUnreadCountUser1() + 1);
            } else {
                conversation.setUnreadCountUser2(conversation.getUnreadCountUser2() + 1);
            }
            this.updateById(conversation);
        }
    }
    
    /**
     * 清空未读消息数
     */
    @Override
    public void clearUnreadCount(Integer conversationId, Integer userId) {
        Conversation conversation = this.getById(conversationId);
        if (conversation != null) {
            if (conversation.getUser1Id().equals(userId)) {
                conversation.setUnreadCountUser1(0);
            } else {
                conversation.setUnreadCountUser2(0);
            }
            this.updateById(conversation);
        }
    }
}
