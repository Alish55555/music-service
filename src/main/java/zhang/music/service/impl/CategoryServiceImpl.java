package zhang.music.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import zhang.music.mapper.CategoryMapper;
import zhang.music.mapper.PlaylistMapper;
import zhang.music.mapper.SongMapper;
import zhang.music.pojo.po.Category;
import zhang.music.pojo.po.Playlist;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.po.Song;
import zhang.music.pojo.vo.CategoryVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.service.CategoryService;

import java.util.ArrayList;
import java.util.List;

/**
 * 分类服务实现类（后台管理）
 */
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Autowired
    private SongMapper songMapper;
    
    @Autowired
    private PlaylistMapper playlistMapper;

    /**
     * 分页查询分类列表
     * @param queryPage 分页参数（包含页码、每页大小、搜索关键词）
     * @return 分页结果（包含总记录数和分类列表）
     */
    @Override
    public QueryPageVO<CategoryVO> getPageList(QueryPage queryPage) {
        // 从自定义 QueryPage 中提取分页参数
        Integer current = queryPage.getCurrent();
        Integer size = queryPage.getSize();
        
        // 创建 MyBatis-Plus 的 Page 对象
        Page<Category> mpPage = new Page<>(current, size);
        
        // 构建查询条件
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        
        // 分类名称模糊搜索
        if (queryPage.getKeyword() != null && !queryPage.getKeyword().isEmpty()) {
            wrapper.like(Category::getName, queryPage.getKeyword());
        }
        
        // 分类类型筛选
        if (queryPage.getCategoryType() != null) {
            wrapper.eq(Category::getType, queryPage.getCategoryType());
        }
        
        // 执行分页查询
        Page<Category> result = baseMapper.selectPage(mpPage, wrapper);
        
        // 转换为 PageVO 并统计每个分类的歌曲数量
        QueryPageVO<CategoryVO> pageVO = new QueryPageVO<>();
        pageVO.setTotal(result.getTotal());
        
        List<CategoryVO> records = new ArrayList<>();
        for (Category category : result.getRecords()) {
            // 使用 BeanUtil 拷贝基础属性
            CategoryVO categoryVO = BeanUtil.copyProperties(category, CategoryVO.class);
            
            // 根据分类类型统计关联数量
            Integer connectCount;
            if (category.getType() == 1) {
                // 歌曲分类：统计歌曲数量
                LambdaQueryWrapper<Song> songWrapper = new LambdaQueryWrapper<>();
                songWrapper.eq(Song::getCategoryId, category.getId());
                connectCount = Math.toIntExact(songMapper.selectCount(songWrapper));
            } else if (category.getType() == 2) {
                // 歌单分类：统计歌单数量
                LambdaQueryWrapper<Playlist> playlistWrapper = new LambdaQueryWrapper<>();
                playlistWrapper.eq(Playlist::getCategoryId, category.getId());
                connectCount = Math.toIntExact(playlistMapper.selectCount(playlistWrapper));
            } else {
                connectCount = 0;
            }
            categoryVO.setConnectCount(connectCount);
            
            records.add(categoryVO);
        }
        pageVO.setRecords(records);
        
        return pageVO;
    }

    /**
     * 新增分类
     * @param name 分类名称
     * @param type 分类类型（1-歌曲分类 2-歌单分类）
     * @param description 分类描述（可选）
     */
    @Override
    public void addCategory(String name, Byte type, String description) {
        // 检查名称是否重复
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Category::getName, name);
        Long count = this.count(wrapper);
        
        if (count > 0) {
            throw new RuntimeException("分类名称已存在");
        }
        
        // 创建分类对象并保存
        Category category = new Category();
        category.setName(name);
        category.setType(type);
        category.setDescription(description);
        save(category);
    }

    /**
     * 修改分类
     * @param id 分类 ID
     * @param name 分类名称
     * @param type 分类类型（1-歌曲分类 2-歌单分类）
     * @param description 分类描述（可选）
     */
    @Override
    public void updateCategory(Integer id, String name, Byte type, String description) {
        // 检查 ID 是否存在
        Category oldCategory = getById(id);
        if (oldCategory == null) {
            throw new RuntimeException("分类不存在");
        }
        
        // 如果修改了名称，检查新名称是否与其他分类重复
        if (!oldCategory.getName().equals(name)) {
            LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Category::getName, name);
            wrapper.ne(Category::getId, id);
            Long count = this.count(wrapper);
            
            if (count > 0) {
                throw new RuntimeException("分类名称已存在");
            }
        }
        
        // 更新分类
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        category.setType(type);
        // 如果提供了描述字段则更新，否则保持原值
        if (description != null) {
            category.setDescription(description);
        }
        updateById(category);
    }

    /**
     * 删除分类（支持单个或批量）
     * @param ids 分类 ID 列表
     */
    @Override
    public void delete(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("请选择要删除的分类");
        }
        
        // 检查每个分类是否可以删除
        for (Integer id : ids) {
            // 检查分类是否存在
            Category category = this.getById(id);
            if (category == null) {
                throw new RuntimeException("分类不存在：ID=" + id);
            }
            
            // 检查该分类下是否有歌曲
            LambdaQueryWrapper<Song> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Song::getCategoryId, id);
            Long count = songMapper.selectCount(wrapper);
            
            if (count > 0) {
                throw new RuntimeException("分类 '" + category.getName() + "' 下存在歌曲，不能删除");
            }
        }
        
        // 批量删除分类
        removeByIds(ids);
    }

    /**
     * 根据分类类型查询所有分类
     * @param type 分类类型（1-歌曲分类 2-歌单分类）
     * @return 该类型下的所有分类列表
     */
    @Override
    public List<Category> listByType(Byte type) {
        // 构建查询条件
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Category::getType, type);
        
        return list(wrapper);
    }
}
