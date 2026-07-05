package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.po.Carousel;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.service.CarouselService;

import java.util.List;

/**
 * 轮播图管理控制器（后台管理）
 */
@Tag(name = "轮播图管理")
@RestController("userCarouselController")
@RequestMapping("/user/carousel")
public class CarouselController {

    @Autowired
    private CarouselService carouselService;

    /**
     * 查询所有启用的轮播图
     * GET /admin/carousel/list/active
     */
    @Operation(summary = "查询所有启用的轮播图")
    @GetMapping("/list/active")
    public Result<List<Carousel>> listActiveCarousels() {
        List<Carousel> list = carouselService.listActiveCarousels();
        return Result.success(list);
    }
}
