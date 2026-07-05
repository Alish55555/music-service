package zhang.music.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.dto.SongDTO;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.SongService;

import java.util.List;

/**
 * 歌曲管理控制器（后台管理）
 */
@Tag(name = "歌曲管理")
@RestController
@RequestMapping("/admin/song")
public class SongController {

    @Autowired
    private SongService songService;

    /**
     * 1️⃣ 分页查询歌曲列表（带搜索 + 筛选）
     * GET /admin/song/page
     */
    @Operation(summary = "分页查询歌曲列表")
    @GetMapping("/page")
    public Result<QueryPageVO<SongVO>> pageQuery(QueryPage queryPage) {
        QueryPageVO<SongVO> pageVO = songService.pageQuery(queryPage);
        return Result.success(pageVO);
    }

    /**
     * 2️⃣ 新增歌曲
     * POST /admin/song
     */
    @Operation(summary = "新增歌曲")
    @PostMapping
    public Result<Void> addSong(@RequestBody SongDTO songDTO) {
        songService.addSong(songDTO);
        return Result.success();
    }

    /**
     * 3️⃣ 修改歌曲
     * PUT /admin/song
     */
    @Operation(summary = "修改歌曲")
    @PutMapping
    public Result<Void> updateSong(@RequestBody SongDTO songDTO) {
        songService.updateSong(songDTO);
        return Result.success();
    }

    /**
     * 4️⃣ 删除歌曲（支持单个或批量删除）
     * DELETE /admin/song/delete
     */
    @Operation(summary = "删除歌曲")
    @DeleteMapping("/delete")
    public Result<Void> deleteSong(@RequestParam List<Integer> ids) {
        songService.delete(ids);
        return Result.success();
    }

    /**
     * 5️⃣ 设置歌曲状态（上架/下架，支持批量）
     * POST /admin/song/status
     */
    @Operation(summary = "设置歌曲状态")
    @PostMapping("/status")
    public Result<Void> setStatus(@RequestParam List<Integer> ids,
                                   @RequestParam Integer status) {
        songService.changeStatus(ids, status);
        return Result.success();
    }

}
