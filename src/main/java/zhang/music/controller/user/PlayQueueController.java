package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import zhang.music.context.BaseContext;
import zhang.music.pojo.vo.PlayQueueSongVO;
import zhang.music.pojo.vo.Result;
import zhang.music.service.PlayQueueService;

import java.util.List;

/**
 * 播放队列管理控制器（用户端）
 */
@Tag(name = "播放队列管理")
@RestController
@RequestMapping("/user/playqueue")
public class PlayQueueController {
    
    @Autowired
    private PlayQueueService playQueueService;
    
    /**
     * 获取当前播放队列（包含完整歌曲信息）
     * GET /user/playqueue
     * @return 歌曲信息列表
     */
    @Operation(summary = "获取播放队列（完整歌曲信息）")
    @GetMapping
    public Result<List<PlayQueueSongVO>> getQueueWithSongs() {
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        List<PlayQueueSongVO> queue = playQueueService.getQueueWithSongs(userId.longValue());
        return Result.success(queue);
    }
    
    /**
     * 批量添加歌曲到播放队列（支持单个或多个）
     * @param songIds 歌曲ID列表
     * @return 操作结果
     */
    @Operation(summary = "批量添加歌曲到播放队列")
    @PostMapping("/add")
    public Result<Void> addSongsToQueue(@RequestBody List<Long> songIds) {
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        playQueueService.addSongsToQueue(userId.longValue(), songIds);
        return Result.success();
    }
    
    /**
     * 从播放队列中删除单个歌曲
     * @param songId 歌曲ID
     * @return 操作结果
     */
    @Operation(summary = "从播放队列中删除单个歌曲")
    @DeleteMapping("/remove/{songId}")
    public Result<Void> removeSongFromQueue(@PathVariable Long songId) {
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        playQueueService.removeSongFromQueue(userId.longValue(), songId);
        return Result.success();
    }
    
    /**
     * 清空播放队列
     * @return 操作结果
     */
    @Operation(summary = "清空播放队列")
    @DeleteMapping("/clear")
    public Result<Void> clearQueue() {
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        playQueueService.clearQueue(userId.longValue());
        return Result.success();
    }
    
    /**
     * 拖动调整歌曲顺序
     * @param songId 要移动的歌曲ID
     * @param targetIndex 目标位置索引
     * @return 操作结果
     */
    @Operation(summary = "拖动调整歌曲顺序")
    @PutMapping("/move")
    public Result<Void> moveSong(@RequestParam Long songId,
                                       @RequestParam int targetIndex) {
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        boolean success = playQueueService.moveSongV2(userId.longValue(), songId, targetIndex);
        if (success) {
            return Result.success();
        }
        return Result.error("移动失败，请检查参数");
    }
}