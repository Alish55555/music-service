package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.po.CommentLike;

/**
 * 评论点赞服务接口
 */
public interface CommentLikeService extends IService<CommentLike> {
    
    /**
     * 点赞/取消点赞
     * @param commentId 评论ID
     * @param action 操作类型：0-取消点赞，1-点赞
     */
    void toggleLike(Integer commentId, Integer action);

    /**
     * 查询用户是否已点赞指定评论
     * @param commentId 评论ID
     * @param userId 用户ID
     * @return 点赞记录，不存在返回 null
     */
    CommentLike getExistingLike(Integer commentId, Integer userId);
}
