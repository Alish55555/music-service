package zhang.music.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.po.Category;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.CategoryVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.service.CategoryService;

import java.util.List;

/**
 * 分类管理控制器（后台管理）
 */
@Tag(name = "分类管理")
@RestController
@RequestMapping("/admin/category")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    /**
     * 1️⃣ 分页查询分类列表（带搜索）
     * GET /admin/category/page
     */
    @Operation(summary = "分页查询分类列表")
    @GetMapping("/page")
    public Result<QueryPageVO<CategoryVO>> pageList(QueryPage queryPage) {
        QueryPageVO<CategoryVO> pageVO = categoryService.getPageList(queryPage);
        return Result.success(pageVO);
    }

    /**
     * 查询所有歌曲分类（type=1）
     * GET /admin/category/list/song
     */
    @Operation(summary = "查询所有歌曲分类")
    @GetMapping("/list/song")
    public Result<List<Category>> listSongCategories() {
        List<Category> list = categoryService.listByType((byte)1);
        return Result.success(list);
    }

    /**
     * 查询所有歌单分类（type=2）
     * GET /admin/category/list/playlist
     */
    @Operation(summary = "查询所有歌单分类")
    @GetMapping("/list/playlist")
    public Result<List<Category>> listPlaylistCategories() {
        List<Category> list = categoryService.listByType((byte)2);
        return Result.success(list);
    }

    /**
     * 2️⃣ 新增分类
     * POST /admin/category
     */
    @Operation(summary = "新增分类")
    @PostMapping
    public Result<Void> addCategory(@RequestParam String name, 
                                     @RequestParam Byte type,
                                     @RequestParam(required = false) String description) {
        categoryService.addCategory(name, type, description);
        return Result.success();
    }

    /**
     * 3️⃣ 修改分类
     * PUT /admin/category
     */
    @Operation(summary = "修改分类")
    @PutMapping
    public Result<Void> updateCategory(@RequestParam Integer id, 
                                        @RequestParam String name,
                                        @RequestParam Byte type,
                                        @RequestParam(required = false) String description) {
        categoryService.updateCategory(id, name, type, description);
        return Result.success();
    }

    /**
     * 4️⃣ 删除分类（支持单个或批量删除）
     * DELETE /admin/category/delete
     */
    @Operation(summary = "删除分类")
    @DeleteMapping("/delete")
    public Result<Void> deleteCategory(@RequestParam List<Integer> ids) {
        categoryService.delete(ids);
        return Result.success();
    }
}
