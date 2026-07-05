package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.dto.CommentDTO;
import zhang.music.pojo.po.Comment;
import zhang.music.pojo.vo.CommentVO;
import zhang.music.pojo.vo.QueryPageVO;

/**
 * 评论服务接口（用户端）
 */
public interface CommentService extends IService<Comment> {
    
    /**
     * 分页查询评论列表（按点赞量降序）
     * @param songId 歌曲ID
     * @param current 当前页码
     * @param size 每页大小
     * @param parentId 父评论ID（为空时查询楼主评论，不为空时查询该评论下的子评论）
     * @return 分页结果
     */
    QueryPageVO<CommentVO> pageQueryBySongId(Integer songId, Integer current, Integer size, Integer parentId);
    
    /**
     * 发布评论
     * @param dto 评论信息
     */
    void addComment(CommentDTO dto);
    
    /**
     * 判断评论是否为当前用户的评论
     * @param commentId 评论ID
     * @return true-是当前用户的评论，false-不是
     */
    boolean isCurrentUserComment(Integer commentId);
    
    /**
     * 删除评论（只能删除自己的评论）
     * - 如果是楼主评论（parentId=0），删除该评论及其所有子评论
     * - 如果不是楼主评论，删除该评论及所有回复它的评论
     * @param commentId 评论ID
     */
    void deleteComment(Integer commentId);
}
