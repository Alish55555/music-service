package zhang.music.controller.admin;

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
@RestController
@RequestMapping("/admin/carousel")
public class CarouselController {

    @Autowired
    private CarouselService carouselService;

    /**
     * 1️⃣ 分页查询轮播图列表（带搜索）
     * GET /admin/carousel/page
     */
    @Operation(summary = "分页查询轮播图列表")
    @GetMapping("/page")
    public Result<QueryPageVO<Carousel>> pageList(QueryPage queryPage) {
        QueryPageVO<Carousel> pageVO = carouselService.getPageList(queryPage);
        return Result.success(pageVO);
    }

    /**
     * 2️⃣ 新增轮播图
     * POST /admin/carousel
     */
    @Operation(summary = "新增轮播图")
    @PostMapping
    public Result<Void> addCarousel(@RequestParam String imageUrl,
                                     @RequestParam(required = false) Integer sortOrder,
                                     @RequestParam(required = false) Byte status) {
        carouselService.addCarousel(imageUrl, sortOrder, status);
        return Result.success();
    }

    /**
     * 3️⃣ 修改轮播图
     * PUT /admin/carousel
     */
    @Operation(summary = "修改轮播图")
    @PutMapping
    public Result<Void> updateCarousel(@RequestParam Integer id,
                                        @RequestParam String imageUrl,
                                        @RequestParam(required = false) Integer sortOrder,
                                        @RequestParam(required = false) Byte status) {
        carouselService.updateCarousel(id, imageUrl, sortOrder, status);
        return Result.success();
    }

    /**
     * 4️⃣ 删除轮播图（支持单个或批量删除）
     * DELETE /admin/carousel/delete
     */
    @Operation(summary = "删除轮播图")
    @DeleteMapping("/delete")
    public Result<Void> deleteCarousel(@RequestParam List<Integer> ids) {
        carouselService.delete(ids);
        return Result.success();
    }

    /**
     * 5️⃣ 批量设置轮播图状态
     * PUT /admin/carousel/status
     */
    @Operation(summary = "批量设置轮播图状态")
    @PostMapping("/status")
    public Result<Void> setCarouselStatus(@RequestParam List<Integer> ids,
                                           @RequestParam Byte status) {
        carouselService.setCarouselStatus(ids, status);
        return Result.success();
    }
}
