package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import zhang.music.pojo.po.Region;

/**
 * 地区 Mapper 接口
 */
@Mapper
public interface RegionMapper extends BaseMapper<Region> {
    
}
