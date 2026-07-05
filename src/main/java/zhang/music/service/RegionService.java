package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.po.Region;

import java.util.List;

/**
 * 地区服务接口（后台管理）
 */
public interface RegionService extends IService<Region> {
    
    /**
     * 查询所有地区列表
     */
    List<Region> listAll();
}
