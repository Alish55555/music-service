package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.dto.PlaylistDTO;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.PlaylistVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.PlaylistService;

import java.util.List;

/**
 * 歌单管理控制器（后台管理）
 */
@Tag(name = "歌单管理")
@RestController("userPlaylistController")
@RequestMapping("/user/playlist")
public class PlaylistController {

    @Autowired
    private PlaylistService playlistService;

    /**
     * 新增歌单
     * POST /user/playlist
     */
    @Operation(summary = "新增歌单")
    @PostMapping
    public Result<Integer> addPlaylist(@RequestBody PlaylistDTO playlistDTO, 
                                    @RequestParam(defaultValue = "1") Integer status) {
        Integer playlistId = playlistService.addPlaylist(playlistDTO, status);
        return Result.success(playlistId);
    }

    /**
     * 修改歌单
     * PUT /user/playlist
     */
    @Operation(summary = "修改歌单")
    @PutMapping
    public Result<Void> updatePlaylist(@RequestBody PlaylistDTO playlistDTO) {
        playlistService.updatePlaylist(playlistDTO);
        return Result.success();
    }

    /**
     * 删除歌单
     * DELETE /user/playlist/{id}
     */
    @Operation(summary = "删除歌单")
    @DeleteMapping("/{id}")
    public Result<Void> deletePlaylist(@PathVariable Integer id) {
        playlistService.delete(List.of(id));
        return Result.success();
    }

    /**
     * 查询歌单详情
     * GET /user/playlist/detail/{id}
     */
    @Operation(summary = "查询歌单详情")
    @GetMapping("/detail/{id}")
    public Result<List<SongVO>> getSongsByPlaylistId(@PathVariable Integer id) {
        List<SongVO> songs = playlistService.getSongsByPlaylistId(id);
        return Result.success(songs);
    }

    /**
     * 查询当前用户所有歌单
     * GET /user/playlist/my
     */
    @Operation(summary = "查询当前用户所有歌单")
    @GetMapping("/my")
    public Result<List<PlaylistVO>> getMyPlaylists() {
        List<PlaylistVO> playlists = playlistService.getMyPlaylists();
        return Result.success(playlists);
    }

    /**
     * 查询热门歌单 TOP20（按播放量排序）
     * GET /admin/playlist/top20?status=1
     */
    @Operation(summary = "查询热门歌单 TOP20")
    @GetMapping("/top20")
    public Result<List<PlaylistVO>> getTop10Playlists(@RequestParam(defaultValue = "1") Integer status) {
        List<PlaylistVO> playlists = playlistService.getTop20ByPlayCountAndStatus(status);
        return Result.success(playlists);
    }
    
    /**
     * 添加歌曲到歌单
     * POST /user/playlist/{playlistId}/song/{songId}
     */
    @Operation(summary = "添加歌曲到歌单")
    @PostMapping("/{playlistId}/song/{songId}")
    public Result<Void> addSongToPlaylist(@PathVariable Integer playlistId, 
                                          @PathVariable Integer songId) {
        playlistService.addSongToPlaylist(playlistId, songId);
        return Result.success();
    }
    
    /**
     * 从歌单移除歌曲
     * DELETE /user/playlist/{playlistId}/song/{songId}
     */
    @Operation(summary = "从歌单移除歌曲")
    @DeleteMapping("/{playlistId}/song/{songId}")
    public Result<Void> removeSongFromPlaylist(@PathVariable Integer playlistId, 
                                               @PathVariable Integer songId) {
        playlistService.removeSongFromPlaylist(playlistId, songId);
        return Result.success();
    }



}
