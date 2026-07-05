package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.vo.Result;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.PlayRecordService;

import java.util.List;

/**
 * 播放记录管理控制器（用户端）
 */
@Tag(name = "播放记录管理")
@RestController("userPlayRecordController")
@RequestMapping("/user/playrecord")
public class PlayRecordController {

    @Autowired
    private PlayRecordService playRecordService;

    /**
     * 添加歌曲到播放记录
     * POST /user/playrecord/{songId}
     */
    @Operation(summary = "添加歌曲到播放记录")
    @PostMapping("/{songId}")
    public Result<Void> addPlayRecord(@PathVariable Integer songId) {
        playRecordService.addPlayRecord(songId);
        return Result.success();
    }

    /**
     * 查询当前用户的最近播放歌曲列表
     * GET /user/playrecord/recent
     */
    @Operation(summary = "查询最近播放歌曲列表")
    @GetMapping("/recent")
    public Result<List<SongVO>> getMyRecentSongs() {
        List<SongVO> songs = playRecordService.getMyRecentSongs();
        return Result.success(songs);
    }

    /**
     * 删除指定歌曲的播放记录
     * DELETE /user/playrecord/{songId}
     */
    @Operation(summary = "删除指定歌曲的播放记录")
    @DeleteMapping("/{songId}")
    public Result<Void> deleteRecentSong(@PathVariable Integer songId) {
        playRecordService.deleteRecentSong(songId);
        return Result.success();
    }

    /**
     * 清空当前用户的所有播放记录
     * DELETE /user/playrecord/clear
     */
    @Operation(summary = "清空所有播放记录")
    @DeleteMapping("/clear")
    public Result<Void> clearAllRecentSongs() {
        playRecordService.clearAllRecentSongs();
        return Result.success();
    }
}
