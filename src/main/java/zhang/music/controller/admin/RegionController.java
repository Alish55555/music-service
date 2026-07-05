package zhang.music.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import zhang.music.pojo.po.Region;
import zhang.music.pojo.vo.Result;
import zhang.music.service.RegionService;

import java.util.List;

/**
 * 地区管理控制器（后台管理）
 */
@Tag(name = "地区管理")
@RestController
@RequestMapping("/admin/region")
public class RegionController {

    @Autowired
    private RegionService regionService;

    /**
     * 查询所有地区列表
     * GET /admin/region/list
     */
    @Operation(summary = "查询所有地区列表")
    @GetMapping("/list")
    public Result<List<Region>> list() {
        List<Region> list = regionService.listAll();
        return Result.success(list);
    }
}
