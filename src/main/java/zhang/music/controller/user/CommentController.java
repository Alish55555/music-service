package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.dto.CommentDTO;
import zhang.music.pojo.vo.CommentVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.service.CommentService;

/**
 * 评论管理控制器（用户端）
 */
@Tag(name = "评论管理")
@RestController("userCommentController")
@RequestMapping("/user/comment")
public class CommentController {

    @Autowired
    private CommentService commentService;

    /**
     * 分页查询评论列表
     * GET /user/comment/page?songId=1&current=1&size=10&parentId=1
     * 如果 parentId 为空，则查询楼主评论；如果不为空，则查询该评论下的子评论
     */
    @Operation(summary = "分页查询评论列表")
    @GetMapping("/page")
    public Result<QueryPageVO<CommentVO>> pageQuery(
            @RequestParam Integer songId,
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer parentId) {
        QueryPageVO<CommentVO> pageVO = commentService.pageQueryBySongId(songId, current, size, parentId);
        return Result.success(pageVO);
    }

    /**
     * 发布评论
     * POST /user/comment/add
     */
    @Operation(summary = "发布评论")
    @PostMapping("/add")
    public Result<Void> addComment(@RequestBody CommentDTO dto) {
        commentService.addComment(dto);
        return Result.success();
    }
    
    /**
     * 判断评论是否为当前用户的评论
     * GET /user/comment/is-mine/{commentId}
     */
    @Operation(summary = "判断评论是否为当前用户的评论")
    @GetMapping("/is-mine/{commentId}")
    public Result<Boolean> isCurrentUserComment(@PathVariable Integer commentId) {
        boolean isMine = commentService.isCurrentUserComment(commentId);
        return Result.success(isMine);
    }
    
    /**
     * 删除评论
     * DELETE /user/comment/delete/{commentId}
     */
    @Operation(summary = "删除评论")
    @DeleteMapping("/delete/{commentId}")
    public Result<Void> deleteComment(@PathVariable Integer commentId) {
        commentService.deleteComment(commentId);
        return Result.success();
    }
}
