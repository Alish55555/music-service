package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.po.Carousel;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.QueryPageVO;

import java.util.List;

/**
 * 轮播图服务接口（后台管理）
 */
public interface CarouselService extends IService<Carousel> {
    
    /**
     * 分页查询轮播图列表
     */
    QueryPageVO<Carousel> getPageList(QueryPage queryPage);
    
    /**
     * 新增轮播图
     */
    void addCarousel(String imageUrl, Integer sortOrder, Byte status);
    
    /**
     * 修改轮播图
     */
    void updateCarousel(Integer id, String imageUrl, Integer sortOrder, Byte status);
    
    /**
     * 删除轮播图（支持单个或批量）
     */
    void delete(List<Integer> ids);
    
    /**
     * 查询所有启用的轮播图（按排序排序）
     */
    List<Carousel> listActiveCarousels();
    
    /**
     * 批量设置轮播图状态
     */
    void setCarouselStatus(List<Integer> ids, Byte status);
}
