package zhang.music.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import zhang.music.mapper.RegionMapper;
import zhang.music.pojo.po.Region;
import zhang.music.service.RegionService;

import java.util.List;

/**
 * 地区服务实现类（后台管理）
 */
@Service
public class RegionServiceImpl extends ServiceImpl<RegionMapper, Region> implements RegionService {

    /**
     * 查询所有地区列表
     * @return 地区列表
     */
    @Override
    public List<Region> listAll() {
        // 查询所有地区
        LambdaQueryWrapper<Region> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(Region::getId); // 按 ID 升序排列
        
        return this.list(wrapper);
    }
}
