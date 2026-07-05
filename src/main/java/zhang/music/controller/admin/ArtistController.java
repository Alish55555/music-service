package zhang.music.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.dto.ArtistDTO;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.ArtistVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.service.ArtistService;

import java.util.List;

/**
 * 歌手管理控制器（后台管理）
 */
@Tag(name = "歌手管理")
@RestController
@RequestMapping("/admin/artist")
public class ArtistController {

    @Autowired
    private ArtistService artistService;

    /**
     * 1️⃣ 歌手列表（分页 + 搜索 + 筛选）
     * GET /admin/artist/list
     */
    @Operation(summary = "查询歌手列表")
    @GetMapping("/page")
    public Result<QueryPageVO<ArtistVO>> PageQuery(QueryPage queryPage) {
        QueryPageVO<ArtistVO> result = artistService.PageQuery(queryPage);
        return Result.success(result);
    }

    /**
     * 2️⃣ 新增歌手
     * POST /admin/artist/add
     */
    @Operation(summary = "新增歌手")
    @PostMapping("/add")
    public Result<Void> add(@RequestBody ArtistDTO dto) {
        artistService.add(dto);
        return Result.success();
    }

    /**
     * 3️⃣ 编辑歌手
     * PUT /admin/artist/edit
     */
    @Operation(summary = "编辑歌手")
    @PutMapping("/edit")
    public Result<Void> edit(@RequestBody ArtistDTO dto) {
        artistService.edit(dto);
        return Result.success();
    }

    /**
     * 4️⃣ 删除歌手（单个或批量）
     * DELETE /admin/artist/delete
     */
    @Operation(summary = "删除歌手")
    @DeleteMapping("/delete")
    public Result<Void> delete(@RequestParam List<Integer> ids) {
        artistService.delete(ids);
        return Result.success();
    }

    /**
     * 5️⃣ 启用/禁用歌手
     * POST /admin/artist/status
     */
    @Operation(summary = "更改歌手状态")
    @PostMapping("/status")
    public Result<Void> changeStatus(@RequestParam List<Integer> ids,
                                     @RequestParam Integer status) {
        artistService.changeStatus(ids, status);
        return Result.success();
    }

    /**
     * 6️⃣ 根据 ID 查询歌手姓名
     * GET /admin/artist/name/{id}
     */
    @Operation(summary = "根据 ID 查询歌手姓名")
    @GetMapping("/name/{id}")
    public Result<String> getNameById(@PathVariable Integer id) {
        String name = artistService.getNameById(id);
        if (name != null) {
            return Result.success(name);
        } else {
            return Result.error("歌手不存在");
        }
    }
}
