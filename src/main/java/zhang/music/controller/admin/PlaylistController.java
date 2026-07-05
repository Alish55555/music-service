package zhang.music.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import zhang.music.pojo.dto.PlaylistDTO;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.PlaylistVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.PlaylistService;

/**
 * 歌单管理控制器（后台管理）
 */
@Tag(name = "歌单管理")
@RestController
@RequestMapping("/admin/playlist")
public class PlaylistController {

    @Autowired
    private PlaylistService playlistService;

    /**
     * 分页查询歌单列表（带搜索 + 筛选）
     * GET /admin/playlist/page
     */
    @Operation(summary = "分页查询歌单列表")
    @GetMapping("/page")
    public Result<QueryPageVO<PlaylistVO>> PageQuery(QueryPage queryPage) {
        QueryPageVO<PlaylistVO> pageVO = playlistService.PageQuery(queryPage);
        return Result.success(pageVO);
    }


    /**
     * 5️⃣ 删除歌单（支持单个或批量删除）
     * DELETE /admin/playlist/delete
     */
    @Operation(summary = "删除歌单")
    @DeleteMapping("/delete")
    public Result<Void> deletePlaylist(@RequestParam List<Integer> ids) {
        playlistService.delete(ids);
        return Result.success();
    }

    /**
     * 设置歌单状态（上架/下架，支持批量）
     * POST /admin/playlist/status
     */
    @Operation(summary = "设置歌单状态")
    @PostMapping("/status")
    public Result<Void> setStatus(@RequestParam List<Integer> ids,
                                   @RequestParam Integer status) {
        playlistService.changeStatus(ids, status);
        return Result.success();
    }

    /**
     * 查询歌单详情
     * GET /admin/playlist/{id}
     */
    @Operation(summary = "查询歌单详情")
    @GetMapping("/{id}")
    public Result<List<SongVO>> getSongsByPlaylistId(@PathVariable Integer id) {
        List<SongVO> songs = playlistService.getSongsByPlaylistId(id);
        return Result.success(songs);
    }

}
