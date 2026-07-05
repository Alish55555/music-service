package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.po.Category;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.CategoryVO;
import zhang.music.pojo.vo.QueryPageVO;

import java.util.List;

/**
 * 分类服务接口（后台管理）
 */
public interface CategoryService extends IService<Category> {
    
    /**
     * 分页查询分类列表
     */
    QueryPageVO<CategoryVO> getPageList(QueryPage queryPage);
    
    /**
     * 新增分类
     */
    void addCategory(String name, Byte type, String description);
    
    /**
     * 修改分类
     */
    void updateCategory(Integer id, String name, Byte type, String description);
    
    /**
     * 删除分类（支持单个或批量）
     */
    void delete(List<Integer> ids);
    
    /**
     * 根据分类类型查询所有分类
     * @param type 分类类型（1-歌曲分类 2-歌单分类）
     * @return 该类型下的所有分类列表
     */
    List<Category> listByType(Byte type);
}
