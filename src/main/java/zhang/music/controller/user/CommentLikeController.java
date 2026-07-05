package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.context.BaseContext;
import zhang.music.pojo.po.CommentLike;
import zhang.music.pojo.vo.Result;
import zhang.music.service.CommentLikeService;

/**
 * 评论点赞控制器（用户端）
 */
@Tag(name = "评论点赞管理")
@RestController("userCommentLikeController")
@RequestMapping("/user/comment/like")
public class CommentLikeController {

    @Autowired
    private CommentLikeService commentLikeService;

    /**
     * 点赞/取消点赞
     * POST /user/comment/like/toggle/{commentId}/{action}
     * @param commentId 评论ID
     * @param action 操作类型：0-取消点赞，1-点赞
     */
    @Operation(summary = "点赞/取消点赞")
    @PostMapping("/toggle/{commentId}/{action}")
    public Result<Void> toggleLike(@PathVariable Integer commentId, @PathVariable Integer action) {
        commentLikeService.toggleLike(commentId, action);
        return Result.success();
    }

    /**
     * 查询当前用户是否已点赞该评论
     * GET /user/comment/like/status/{commentId}
     */
    @Operation(summary = "查询点赞状态")
    @GetMapping("/status/{commentId}")
    public Result<Boolean> isLiked(@PathVariable Integer commentId) {
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            return Result.success(false);
        }
        
        CommentLike existingLike = commentLikeService.getExistingLike(commentId, userId);
        return Result.success(existingLike != null);
    }
}
