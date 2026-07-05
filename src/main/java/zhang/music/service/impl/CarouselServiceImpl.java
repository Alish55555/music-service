package zhang.music.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import zhang.music.mapper.CarouselMapper;
import zhang.music.pojo.po.Carousel;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.service.CarouselService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 轮播图服务实现类（后台管理）
 */
@Service
public class CarouselServiceImpl extends ServiceImpl<CarouselMapper, Carousel> implements CarouselService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String CAROUSEL_ACTIVE_KEY = "user:carousel:active";

    /**
     * 分页查询轮播图列表
     * @param queryPage 分页参数（包含页码、每页大小、搜索关键词）
     * @return 分页结果（包含总记录数和轮播图列表）
     */
    @Override
    public QueryPageVO<Carousel> getPageList(QueryPage queryPage) {
        // 从自定义 QueryPage 中提取分页参数
        Integer current = queryPage.getCurrent();
        Integer size = queryPage.getSize();
        
        // 创建 MyBatis-Plus 的 Page 对象
        Page<Carousel> mpPage = new Page<>(current, size);
        
        // 构建查询条件
        LambdaQueryWrapper<Carousel> wrapper = new LambdaQueryWrapper<>();
        
        // 状态筛选
        if (queryPage.getStatus() != null) {
            wrapper.eq(Carousel::getStatus, queryPage.getStatus());
        }
        
        // 执行分页查询
        Page<Carousel> result = baseMapper.selectPage(mpPage, wrapper);
        
        // 转换为 PageVO
        QueryPageVO<Carousel> pageVO = new QueryPageVO<>();
        pageVO.setTotal(result.getTotal());
        
        List<Carousel> records = new ArrayList<>();
        for (Carousel carousel : result.getRecords()) {
            records.add(carousel);
        }
        pageVO.setRecords(records);
        
        return pageVO;
    }

    /**
     * 新增轮播图
     * @param imageUrl 轮播图图片 URL
     * @param sortOrder 排序值
     * @param status 状态（0-禁用 1-启用）
     */
    @Override
    public void addCarousel(String imageUrl, Integer sortOrder, Byte status) {
        // 创建轮播图对象并保存
        Carousel carousel = new Carousel();
        carousel.setImageUrl(imageUrl);
        carousel.setSortOrder(sortOrder != null ? sortOrder : 0);
        carousel.setStatus(status != null ? status : 1);
        carousel.setCreateTime(LocalDateTime.now());
        carousel.setUpdateTime(LocalDateTime.now());
        save(carousel);
        
        // 清除缓存
        redisTemplate.delete(CAROUSEL_ACTIVE_KEY);
    }

    /**
     * 修改轮播图
     * @param id 轮播图 ID
     * @param imageUrl 轮播图图片 URL
     * @param sortOrder 排序值
     * @param status 状态（0-禁用 1-启用）
     */
    @Override
    public void updateCarousel(Integer id, String imageUrl, Integer sortOrder, Byte status) {
        // 检查 ID 是否存在
        Carousel oldCarousel = getById(id);
        if (oldCarousel == null) {
            throw new RuntimeException("轮播图不存在");
        }
        
        // 更新轮播图
        Carousel carousel = new Carousel();
        carousel.setId(id);
        carousel.setImageUrl(imageUrl);
        carousel.setSortOrder(sortOrder != null ? sortOrder : 0);
        carousel.setStatus(status != null ? status : 1);
        carousel.setUpdateTime(LocalDateTime.now());
        updateById(carousel);
        
        // 清除缓存
        redisTemplate.delete(CAROUSEL_ACTIVE_KEY);
    }

    /**
     * 删除轮播图（支持单个或批量）
     * @param ids 轮播图 ID 列表
     */
    @Override
    public void delete(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("请选择要删除的轮播图");
        }
        
        // 检查每个轮播图是否存在
        for (Integer id : ids) {
            Carousel carousel = this.getById(id);
            if (carousel == null) {
                throw new RuntimeException("轮播图不存在：ID=" + id);
            }
        }
        
        // 批量删除轮播图
        removeByIds(ids);
        
        // 清除缓存
        redisTemplate.delete(CAROUSEL_ACTIVE_KEY);
    }

    /**
     * 查询所有启用的轮播图（按排序排序）
     * @return 所有启用的轮播图列表
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<Carousel> listActiveCarousels() {
        // 先从缓存中获取
        List<Carousel> cachedList = (List<Carousel>) redisTemplate.opsForValue().get(CAROUSEL_ACTIVE_KEY);
        if (cachedList != null && !cachedList.isEmpty()) {
            return cachedList;
        }
        
        // 缓存不存在，查询数据库
        LambdaQueryWrapper<Carousel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Carousel::getStatus, 1)
               .orderByAsc(Carousel::getSortOrder);
        
        List<Carousel> list = list(wrapper);
        
        // 存入缓存，设置5分钟过期时间
        if (list != null && !list.isEmpty()) {
            redisTemplate.opsForValue().set(CAROUSEL_ACTIVE_KEY, list, 5, TimeUnit.MINUTES);
        }
        
        return list;
    }

    /**
     * 批量设置轮播图状态
     * @param ids 轮播图 ID 列表
     * @param status 状态：0-禁用 1-启用
     */
    @Override
    public void setCarouselStatus(List<Integer> ids, Byte status) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("请选择要设置的轮播图");
        }
        
        // 检查所有轮播图是否存在
        for (Integer id : ids) {
            Carousel carousel = this.getById(id);
            if (carousel == null) {
                throw new RuntimeException("轮播图不存在：ID=" + id);
            }
        }
        
        // 批量更新状态
        for (Integer id : ids) {
            Carousel carousel = new Carousel();
            carousel.setId(id);
            carousel.setStatus(status);
            carousel.setUpdateTime(LocalDateTime.now());
            updateById(carousel);
        }
        
        // 清除缓存
        redisTemplate.delete(CAROUSEL_ACTIVE_KEY);
    }
}
