package zhang.music.service;

import zhang.music.pojo.po.OfflineMessage;

import java.util.List;

/**
 * 离线消息服务接口
 */
public interface OfflineMessageService {
    
    /**
     * 获取用户的离线消息列表
     * @param userId 用户ID
     * @return 离线消息列表
     */
    List<OfflineMessage> getOfflineMessages(Integer userId);
    
    /**
     * 标记离线消息为已读并删除
     * @param userId 用户ID
     */
    void markAsReadAndDelete(Integer userId);
    
    /**
     * 获取用户未读离线消息数量
     * @param userId 用户ID
     * @return 未读消息数量
     */
    Integer getUnreadCount(Integer userId);
}
