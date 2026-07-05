package zhang.music.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import zhang.music.mapper.ArtistMapper;
import zhang.music.mapper.RegionMapper;
import zhang.music.mapper.SongMapper;
import zhang.music.pojo.dto.ArtistDTO;
import zhang.music.pojo.po.Artist;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.po.Region;
import zhang.music.pojo.po.Song;
import zhang.music.pojo.vo.ArtistVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.service.ArtistService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 歌手服务实现类（后台管理）
 */
@Service
public class ArtistServiceImpl extends ServiceImpl<ArtistMapper, Artist> implements ArtistService {

    @Autowired
    private RegionMapper regionMapper;
    
    @Autowired
    private SongMapper songMapper;

    /**
     * 分页查询歌手列表
     * @param queryPage 查询条件
     * @return 分页结果
     */
    @Override
    public QueryPageVO<ArtistVO> PageQuery(QueryPage queryPage) {
        // 创建 MyBatis-Plus 的 Page 对象
        Integer current = queryPage.getCurrent() != null ? queryPage.getCurrent() : 1;
        Integer size = queryPage.getSize() != null ? queryPage.getSize() : 10;
        Page<Artist> mpPage = new Page<>(current, size);
        
        // 构建查询条件
        LambdaQueryWrapper<Artist> wrapper = new LambdaQueryWrapper<>();
        
        // 按歌手名称模糊搜索
        if (queryPage.getKeyword() != null && !queryPage.getKeyword().isEmpty()) {
            wrapper.like(Artist::getName, queryPage.getKeyword());
        }
        
        // 按地区 ID 筛选
        if (queryPage.getRegionId() != null) {
            wrapper.eq(Artist::getRegionId, queryPage.getRegionId());
        }
        
        // 按状态筛选
        if (queryPage.getStatus() != null) {
            wrapper.eq(Artist::getStatus, queryPage.getStatus());
        }
        
        // 按类型筛选
        if (queryPage.getType() != null) {
            wrapper.eq(Artist::getType, queryPage.getType());
        }
        
        // 执行分页查询
        Page<Artist> result = baseMapper.selectPage(mpPage, wrapper);
        
        // 转换为 PageVO 并关联地区信息
        QueryPageVO<ArtistVO> pageVO = new QueryPageVO<>();
        pageVO.setTotal(result.getTotal());
        
        List<ArtistVO> records = new ArrayList<>();
        for (Artist artist : result.getRecords()) {
            // 使用 BeanUtil 拷贝基础属性
            ArtistVO artistVO = BeanUtil.copyProperties(artist, ArtistVO.class);
            
            // 查询地区名称
            Region region = regionMapper.selectById(artist.getRegionId());
            if (region != null) {
                artistVO.setRegionName(region.getName());
            }
            
            // 统计该歌手的歌曲数量
            LambdaQueryWrapper<Song> songWrapper = new LambdaQueryWrapper<>();
            songWrapper.eq(Song::getArtistId, artist.getId());
            Integer songCount = Math.toIntExact(songMapper.selectCount(songWrapper));
            artistVO.setSongCount(songCount);
            
            records.add(artistVO);
        }
        pageVO.setRecords(records);
        
        return pageVO;
    }

    /**
     * 新增歌手
     * @param dto 歌手信息
     */
    @Override
    public void add(ArtistDTO dto) {
        // 检查歌手名称是否重复
        LambdaQueryWrapper<Artist> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Artist::getName, dto.getName());
        Long count = this.count(wrapper);
        
        if (count > 0) {
            throw new RuntimeException("歌手名称已存在");
        }
        
        // 创建歌手对象并保存
        Artist artist = new Artist();
        BeanUtil.copyProperties(dto, artist);
        artist.setSongCount(0); // 默认为 0
        artist.setStatus(1); // 默认为正常
        
        save(artist);
    }

    /**
     * 编辑歌手
     * @param dto 歌手信息
     */
    @Override
    public void edit(ArtistDTO dto) {
        // 检查 ID 是否存在
        Artist oldArtist = getById(dto.getId());
        if (oldArtist == null) {
            throw new RuntimeException("歌手不存在");
        }
        
        // 如果修改了歌手名称，检查是否与其他歌手重复
        if (!oldArtist.getName().equals(dto.getName())) {
            LambdaQueryWrapper<Artist> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Artist::getName, dto.getName())
                   .ne(Artist::getId, dto.getId());
            Long count = this.count(wrapper);
            
            if (count > 0) {
                throw new RuntimeException("歌手名称已存在");
            }
        }
        
        // 更新歌手
        Artist artist = new Artist();
        BeanUtil.copyProperties(dto, artist);
        artist.setUpdateTime(LocalDateTime.now());
        
        updateById(artist);
    }

    /**
     * 删除歌手（支持批量）
     * @param ids 歌手 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("请选择要删除的歌手");
        }
        
        // 检查是否有歌曲关联
        for (Integer id : ids) {
            LambdaQueryWrapper<Song> songWrapper = new LambdaQueryWrapper<>();
            songWrapper.eq(Song::getArtistId, id);
            Long songCount = songMapper.selectCount(songWrapper);
            
            if (songCount > 0) {
                throw new RuntimeException("歌手 [" + baseMapper.selectById(id).getName() + "] 下有歌曲，不能删除");
            }
        }
        
        // 批量删除
        this.removeByIds(ids);
    }

    /**
     * 更改歌手状态（支持批量）
     * @param ids 歌手 ID 列表
     * @param status 状态（0-禁用 1-正常）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(List<Integer> ids, Integer status) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("请选择要操作的歌手");
        }
        
        // 验证状态参数
        if (status != 0 && status != 1) {
            throw new RuntimeException("无效的状态值，只能为 0 或 1");
        }
        
        // 批量更新歌手状态
        for (Integer id : ids) {
            Artist artist = getById(id);
            if (artist != null) {
                artist.setStatus(status);
                artist.setUpdateTime(LocalDateTime.now());
                updateById(artist);
                
                // 同步更新该歌手名下所有歌曲的状态
                LambdaQueryWrapper<Song> songWrapper = new LambdaQueryWrapper<>();
                songWrapper.eq(Song::getArtistId, id);
                List<Song> songs = songMapper.selectList(songWrapper);
                
                for (Song song : songs) {
                    song.setStatus(status);
                    songMapper.updateById(song);
                }
            }
        }
    }

    /**
     * 根据 ID 查询歌手姓名
     * @param id 歌手 ID
     * @return 歌手姓名
     */
    @Override
    public String getNameById(Integer id) {
        if (id == null) {
            return null;
        }
        
        Artist artist = getById(id);
        if (artist != null) {
            return artist.getName();
        }
        
        return null;
    }

    /**
     * 用户端查询歌手列表（支持按地区和类型筛选）
     * @param regionId 地区ID
     * @param type 类型：1-男 2-女 3-组合
     * @return 歌手列表
     */
    @Override
    public List<ArtistVO> listForUser(Integer regionId, Integer type) {
        // 构建查询条件
        LambdaQueryWrapper<Artist> wrapper = new LambdaQueryWrapper<>();
        
        // 只查询正常状态的歌手
        wrapper.eq(Artist::getStatus, 1);
        
        // 按地区 ID 筛选
        if (regionId != null) {
            wrapper.eq(Artist::getRegionId, regionId);
        }
        
        // 按类型筛选：1-男 2-女 3-组合
        if (type != null) {
            wrapper.eq(Artist::getType, type);
        }
        
        // 执行查询
        List<Artist> artists = baseMapper.selectList(wrapper);
        
        // 转换为 VO 并关联地区信息
        List<ArtistVO> records = new ArrayList<>();
        for (Artist artist : artists) {
            // 使用 BeanUtil 拷贝基础属性
            ArtistVO artistVO = BeanUtil.copyProperties(artist, ArtistVO.class);
            
            // 查询地区名称
            Region region = regionMapper.selectById(artist.getRegionId());
            if (region != null) {
                artistVO.setRegionName(region.getName());
            }
            
            // 统计该歌手的歌曲数量
            LambdaQueryWrapper<Song> songWrapper = new LambdaQueryWrapper<>();
            songWrapper.eq(Song::getArtistId, artist.getId());
            Integer songCount = Math.toIntExact(songMapper.selectCount(songWrapper));
            artistVO.setSongCount(songCount);
            
            records.add(artistVO);
        }
        
        return records;
    }
}
