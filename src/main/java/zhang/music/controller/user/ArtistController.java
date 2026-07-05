package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.ArtistVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.service.ArtistService;

import java.util.List;

/**
 * 歌手控制器（用户端）
 */
@Tag(name = "歌手管理")
@RestController("userArtistController")
@RequestMapping("/user/artist")
public class ArtistController {

    @Autowired
    private ArtistService artistService;

    /**
     * 查询歌手列表（支持按地区和类型筛选）
     * GET /user/artist/list
     * 
     * @param regionId 地区ID（可选）
     * @param type 类型：1-男 2-女 3-组合（可选）
     * @return 歌手列表
     */
    @Operation(summary = "查询歌手列表")
    @GetMapping("/list")
    public Result<List<ArtistVO>> list(@RequestParam(required = false) Integer regionId,
                                       @RequestParam(required = false) Integer type) {
        List<ArtistVO> result = artistService.listForUser(regionId, type);
        return Result.success(result);
    }
}
