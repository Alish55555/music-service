package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.po.Category;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.CategoryVO;
import zhang.music.pojo.vo.PlaylistVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.service.CategoryService;
import zhang.music.service.PlaylistService;

import java.util.List;

/**
 * 分类管理控制器（后台管理）
 */
@Tag(name = "分类管理")
@RestController("userCategoryController")
@RequestMapping("/user/category")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;
    
    @Autowired
    private PlaylistService playlistService;

    /**
     * 根据分类ID查询对应歌单（不传categoryId则返回所有上架歌单）
     * GET /user/category/list/playlist?categoryId=1
     */
    @Operation(summary = "根据分类ID查询对应歌单")
    @GetMapping("/list/playlist")
    public Result<List<PlaylistVO>> listPlaylistCategories(@RequestParam(required = false) Integer categoryId) {
        List<PlaylistVO> list = playlistService.getPlaylistsByCategoryId(categoryId);
        return Result.success(list);
    }

}
