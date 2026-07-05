package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.dto.ArtistDTO;
import zhang.music.pojo.po.Artist;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.ArtistVO;
import zhang.music.pojo.vo.QueryPageVO;

import java.util.List;

/**
 * 歌手服务接口（后台管理）
 */
public interface ArtistService extends IService<Artist> {
    
    /**
     * 分页查询歌手列表
     */
    QueryPageVO<ArtistVO> PageQuery(QueryPage queryPage);
    
    /**
     * 新增歌手
     */
    void add(ArtistDTO dto);
    
    /**
     * 编辑歌手
     */
    void edit(ArtistDTO dto);
    
    /**
     * 删除歌手（支持批量）
     */
    void delete(List<Integer> ids);
    
    /**
     * 更改歌手状态（支持批量）
     */
    void changeStatus(List<Integer> ids, Integer status);
    
    /**
     * 根据 ID 查询歌手姓名
     * @param id 歌手 ID
     * @return 歌手姓名
     */
    String getNameById(Integer id);
    
    /**
     * 用户端查询歌手列表（支持按地区和类型筛选）
     * @param regionId 地区ID
     * @param type 类型：1-男 2-女 3-组合
     * @return 歌手列表
     */
    List<ArtistVO> listForUser(Integer regionId, Integer type);
}
