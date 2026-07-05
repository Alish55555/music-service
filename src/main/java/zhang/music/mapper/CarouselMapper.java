package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import zhang.music.pojo.po.Carousel;

/**
 * 轮播图 Mapper 接口
 */
@Mapper
public interface CarouselMapper extends BaseMapper<Carousel> {
    
}
