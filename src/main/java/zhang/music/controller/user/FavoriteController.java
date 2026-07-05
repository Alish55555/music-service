package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.vo.Result;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.FavoriteService;

import java.util.List;

/**
 * 喜欢管理控制器（用户端）
 */
@Tag(name = "喜欢管理")
@RestController("userFavoriteController")
@RequestMapping("/user/favorite")
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    /**
     * 切换喜欢状态（喜欢/取消喜欢）
     * POST /user/favorite/toggle/{songId}
     */
    @Operation(summary = "切换喜欢状态")
    @PostMapping("/toggle/{songId}")
    public Result<Boolean> toggleFavorite(@PathVariable Integer songId) {
        Boolean isFavorite = favoriteService.toggleFavorite(songId);
        return Result.success(isFavorite);
    }

    /**
     * 检查歌曲是否已喜欢
     * GET /user/favorite/check/{songId}
     */
    @Operation(summary = "检查是否已喜欢")
    @GetMapping("/check/{songId}")
    public Result<Boolean> checkFavorite(@PathVariable Integer songId) {
        Boolean isFavorite = favoriteService.isFavorite(songId);
        return Result.success(isFavorite);
    }

    /**
     * 查询我喜欢的歌曲列表
     * GET /user/favorite/my
     */
    @Operation(summary = "获取我喜欢的歌曲列表")
    @GetMapping("/my")
    public Result<List<SongVO>> getMyFavorites() {
        List<SongVO> songs = favoriteService.getMyFavorites();
        return Result.success(songs);
    }
}
