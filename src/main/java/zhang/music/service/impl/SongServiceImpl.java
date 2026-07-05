package zhang.music.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import zhang.music.mapper.CategoryMapper;
import zhang.music.mapper.CommentMapper;
import zhang.music.mapper.FavoriteMapper;
import zhang.music.mapper.PlayRecordMapper;
import zhang.music.mapper.PlaylistSongMapper;
import zhang.music.mapper.SongMapper;
import zhang.music.mapper.ArtistMapper;
import zhang.music.pojo.dto.SongDTO;
import zhang.music.pojo.po.Artist;
import zhang.music.pojo.po.Category;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.po.Song;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.SongService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 歌曲服务实现类（后台管理）
 */
@Service
public class SongServiceImpl extends ServiceImpl<SongMapper, Song> implements SongService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String SONG_TOP20_KEY = "user:song:top20";

    @Autowired
    private CategoryMapper categoryMapper;
    
    @Autowired
    private CommentMapper commentMapper;
    
    @Autowired
    private FavoriteMapper favoriteMapper;
    
    @Autowired
    private PlayRecordMapper playRecordMapper;
    
    @Autowired
    private PlaylistSongMapper playlistSongMapper;
    
    @Autowired
    private ArtistMapper artistMapper;

    /**
     * 分页查询歌曲列表
     * @param queryPage 分页参数（包含页码、每页大小、搜索关键词、分类 ID、状态等）
     * @return 分页结果（包含总记录数和歌曲列表）
     */
    @Override
    public QueryPageVO<SongVO> pageQuery(QueryPage queryPage) {
        // 从自定义 QueryPage 中提取分页参数
        Integer current = queryPage.getCurrent();
        Integer size = queryPage.getSize();
        
        // 创建 MyBatis-Plus 的 Page 对象
        Page<Song> mpPage = new Page<>(current, size);
        
        // 构建查询条件
        LambdaQueryWrapper<Song> wrapper = new LambdaQueryWrapper<>();
        
        // 歌曲名称模糊搜索
        if (queryPage.getKeyword() != null && !queryPage.getKeyword().isEmpty()) {
            wrapper.like(Song::getName, queryPage.getKeyword());
        }
        
        // 艺术家模糊搜索
        if (queryPage.getArtistName() != null && !queryPage.getArtistName().trim().isEmpty()) {
            // 根据歌手名称查询歌手 ID
            Artist artist = artistMapper.selectOne(new LambdaQueryWrapper<Artist>().eq(Artist::getName, queryPage.getArtistName().trim()));
            if (artist != null) {
                wrapper.eq(Song::getArtistId, artist.getId());
            } else {
                // 如果歌手不存在，返回空结果
                wrapper.eq(Song::getId, -1);
            }
        }
        
        // 分类 ID 筛选
        if (queryPage.getCategoryId() != null) {
            wrapper.eq(Song::getCategoryId, queryPage.getCategoryId());
        }
        
        // 状态筛选
        if (queryPage.getStatus() != null) {
            wrapper.eq(Song::getStatus, queryPage.getStatus());
        }
        
        // 按创建时间倒序
        wrapper.orderByDesc(Song::getCreateTime);
        
        // 执行分页查询
        Page<Song> result = baseMapper.selectPage(mpPage, wrapper);
        
        // 转换为 PageVO 并关联分类信息
        QueryPageVO<SongVO> pageVO = new QueryPageVO<>();
        pageVO.setTotal(result.getTotal());
        
        List<SongVO> records = new ArrayList<>();
        for (Song song : result.getRecords()) {
            // 使用 BeanUtil 拷贝基础属性
            SongVO songVO = BeanUtil.copyProperties(song, SongVO.class);
            
            // 查询分类名称
            Category category = categoryMapper.selectById(song.getCategoryId());
            if (category != null) {
                songVO.setCategoryName(category.getName());
            }
            
            // 查询歌手名称
            if (song.getArtistId() != null) {
                zhang.music.pojo.po.Artist artist = baseMapper.getArtistById(song.getArtistId());
                if (artist != null) {
                    songVO.setArtistName(artist.getName());
                }
            }
            
            records.add(songVO);
        }
        pageVO.setRecords(records);
        
        return pageVO;
    }

    /**
     * 新增歌曲
     * @param songDTO 歌曲信息
     */
    @Override
    public void addSong(SongDTO songDTO) {
        // 根据歌手名称查询歌手 ID
        Artist artist = artistMapper.selectOne(new LambdaQueryWrapper<Artist>().eq(Artist::getName, songDTO.getArtistName()));
        if (artist == null) {
            throw new RuntimeException("歌手不存在：" + songDTO.getArtistName());
        }
        
        // 检查歌曲名称是否重复（同一歌手下）
        LambdaQueryWrapper<Song> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Song::getName, songDTO.getName())
               .eq(Song::getArtistId, artist.getId());
        Long count = this.count(wrapper);
        
        if (count > 0) {
            throw new RuntimeException("该歌手已存在同名歌曲");
        }
        
        // 转换为实体类
        Song song = new Song();
        BeanUtil.copyProperties(songDTO, song);
        song.setArtistId(artist.getId());
        song.setPlayCount(0); // 初始播放次数为 0
        song.setDownloadCount(0); // 初始下载次数为 0
        song.setStatus(0); // 默认为下架状态
        song.setCreateTime(LocalDateTime.now());
        
        // 保存歌曲
        this.save(song);
    }

    /**
     * 修改歌曲
     * @param songDTO 歌曲信息
     */
    @Override
    public void updateSong(SongDTO songDTO) {
        // 检查 ID 是否存在
        Song oldSong = this.getById(songDTO.getId());
        if (oldSong == null) {
            throw new RuntimeException("歌曲不存在");
        }
        
        // 根据歌手名称查询歌手 ID
        Artist artist = artistMapper.selectOne(new LambdaQueryWrapper<Artist>().eq(Artist::getName, songDTO.getArtistName()));
        if (artist == null) {
            throw new RuntimeException("歌手不存在");
        }
        
        // 如果修改了歌曲名称或歌手，检查是否与其他歌曲重复
        if (!oldSong.getName().equals(songDTO.getName()) || 
            !oldSong.getArtistId().equals(artist.getId())) {
            LambdaQueryWrapper<Song> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Song::getName, songDTO.getName())
                   .eq(Song::getArtistId, artist.getId())
                   .ne(Song::getId, songDTO.getId());
            Long count = this.count(wrapper);
            
            if (count > 0) {
                throw new RuntimeException("该歌手已存在同名歌曲");
            }
        }
        
        // 更新歌曲
        Song song = new Song();
        BeanUtil.copyProperties(songDTO, song);
        song.setArtistId(artist.getId());
        this.updateById(song);
    }

    /**
     * 删除歌曲（支持单个或批量）
     * @param ids 歌曲 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("请选择要删除的歌曲");
        }
        
        // 先删除这些歌曲的所有评论
        LambdaQueryWrapper<zhang.music.pojo.po.Comment> commentWrapper = new LambdaQueryWrapper<>();
        commentWrapper.in(zhang.music.pojo.po.Comment::getSongId, ids);
        commentMapper.delete(commentWrapper);
        
        // 再删除这些歌曲的所有收藏
        LambdaQueryWrapper<zhang.music.pojo.po.Favorite> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.in(zhang.music.pojo.po.Favorite::getSongId, ids);
        favoriteMapper.delete(favoriteWrapper);
        
        // 再删除这些歌曲的所有播放记录
        LambdaQueryWrapper<zhang.music.pojo.po.PlayRecord> playRecordWrapper = new LambdaQueryWrapper<>();
        playRecordWrapper.in(zhang.music.pojo.po.PlayRecord::getSongId, ids);
        playRecordMapper.delete(playRecordWrapper);
        
        // 再删除这些歌曲在所有歌单中的关联
        LambdaQueryWrapper<zhang.music.pojo.po.PlaylistSong> playlistSongWrapper = new LambdaQueryWrapper<>();
        playlistSongWrapper.in(zhang.music.pojo.po.PlaylistSong::getSongId, ids);
        playlistSongMapper.delete(playlistSongWrapper);
        
        // 批量删除
        this.removeByIds(ids);
    }

    /**
     * 更改歌曲状态（支持批量）
     * @param ids 歌曲 ID 列表
     * @param status 状态（0-下架，1-上架）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(List<Integer> ids, Integer status) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("请选择要操作的歌曲");
        }
        
        // 验证状态参数
        if (status != 0 && status != 1) {
            throw new RuntimeException("无效的状态值，只能为 0 或 1");
        }
        
        // 如果是启用歌曲，需要检查歌手状态
        if (status == 1) {
            for (Integer id : ids) {
                Song song = this.getById(id);
                if (song == null) {
                    throw new RuntimeException("歌曲不存在：ID=" + id);
                }
                
                // 查询歌手信息
                zhang.music.pojo.po.Artist artist = baseMapper.getArtistById(song.getArtistId());
                if (artist == null) {
                    throw new RuntimeException("歌手不存在，无法启用歌曲：歌曲 ID=" + id);
                }
                
                // 检查歌手是否被禁用
                if (artist.getStatus() == 0) {
                    throw new RuntimeException("歌手已被禁用，无法启用歌曲：歌曲 ID=" + id + "，歌手：" + artist.getName());
                }
            }
        }
        
        // 批量更新状态
        for (Integer id : ids) {
            Song song = new Song();
            song.setId(id);
            song.setStatus(status);
            this.updateById(song);
        }
        
        // 清除缓存
        redisTemplate.delete(SONG_TOP20_KEY);
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<SongVO> getTop20ByPlayCountAndStatus(Integer status) {
        // 先从缓存中获取
        List<SongVO> cachedList = (List<SongVO>) redisTemplate.opsForValue().get(SONG_TOP20_KEY);
        if (cachedList != null && !cachedList.isEmpty()) {
            return cachedList;
        }
        
        // 缓存不存在，查询数据库
        LambdaQueryWrapper<Song> wrapper = new LambdaQueryWrapper<>();
        
        // 状态筛选
        wrapper.eq(Song::getStatus, status);
        
        // 按播放量倒序排序，取前 20 条
        wrapper.orderByDesc(Song::getPlayCount);
        wrapper.last("LIMIT 20");
        
        // 执行查询
        List<Song> songs = baseMapper.selectList(wrapper);
        
        // 转换为 SongVO
        List<SongVO> songVOList = new ArrayList<>();
        for (Song song : songs) {
            // 使用 BeanUtil 拷贝基础属性
            SongVO songVO = BeanUtil.copyProperties(song, SongVO.class);
            
            // 查询分类名称
            Category category = categoryMapper.selectById(song.getCategoryId());
            if (category != null) {
                songVO.setCategoryName(category.getName());
            }
            
            // 查询歌手名称
            if (song.getArtistId() != null) {
                zhang.music.pojo.po.Artist artist = baseMapper.getArtistById(song.getArtistId());
                if (artist != null) {
                    songVO.setArtistName(artist.getName());
                }
            }
            
            songVOList.add(songVO);
        }
        
        // 存入缓存，设置5分钟过期时间
        if (songVOList != null && !songVOList.isEmpty()) {
            redisTemplate.opsForValue().set(SONG_TOP20_KEY, songVOList, 5, TimeUnit.MINUTES);
        }
        
        return songVOList;
    }
    
    /**
     * 增加歌曲下载次数
     * @param songId 歌曲ID
     */
    @Override
    @Transactional
    public void incrementDownloadCount(Integer songId) {
        // 检查歌曲是否存在
        Song song = this.getById(songId);
        if (song == null) {
            throw new RuntimeException("歌曲不存在");
        }
        
        // 增加下载次数
        song.setDownloadCount(song.getDownloadCount() + 1);
        this.updateById(song);
    }
    
    /**
     * 根据歌手ID查询该歌手的全部歌曲
     * @param artistId 歌手ID
     * @return 歌曲列表
     */
    @Override
    public List<SongVO> getSongsByArtistId(Integer artistId) {
        // 构建查询条件，按歌手ID筛选并启用状态为上架的歌曲
        LambdaQueryWrapper<Song> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Song::getArtistId, artistId)
               .eq(Song::getStatus, 1)  // 只查询上架的歌曲
               .orderByDesc(Song::getCreateTime);  // 按创建时间倒序排列
        
        // 执行查询
        List<Song> songs = baseMapper.selectList(wrapper);
        
        // 转换为 SongVO
        List<SongVO> songVOList = new ArrayList<>();
        for (Song song : songs) {
            // 使用 BeanUtil 拷贝基础属性
            SongVO songVO = BeanUtil.copyProperties(song, SongVO.class);
            
            // 查询分类名称
            Category category = categoryMapper.selectById(song.getCategoryId());
            if (category != null) {
                songVO.setCategoryName(category.getName());
            }
            
            // 查询歌手名称（虽然已知artistId，但为了获取歌手名称仍需查询）
            if (song.getArtistId() != null) {
                zhang.music.pojo.po.Artist artist = baseMapper.getArtistById(song.getArtistId());
                if (artist != null) {
                    songVO.setArtistName(artist.getName());
                }
            }
            
            songVOList.add(songVO);
        }
        
        return songVOList;
    }
    
    /**
     * 根据类型查询排行榜（热歌榜、新歌榜、下载榜）
     * @param type 榜单类型：0-热歌榜（播放量），1-新歌榜（创建时间），2-下载榜（下载次数）
     * @param limit 返回数量，默认10
     * @return 排行榜歌曲列表
     */
    @Override
    public List<SongVO> getChartByType(Integer type, Integer limit) {
        // 参数校验和默认值设置
        if (type == null || (type != 0 && type != 1 && type != 2)) {
            throw new RuntimeException("无效的榜单类型，只能为 0（热歌榜）、1（新歌榜）、2（下载榜）");
        }
        if (limit == null || limit <= 0) {
            limit = 10;  // 默认返回10条
        }
        
        // 构建查询条件，只查询上架的歌曲
        LambdaQueryWrapper<Song> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Song::getStatus, 1);
        
        // 根据类型选择不同的排序方式
        switch (type) {
            case 0:
                // 热歌榜：按播放量降序
                wrapper.orderByDesc(Song::getPlayCount);
                break;
            case 1:
                // 新歌榜：按创建时间降序
                wrapper.orderByDesc(Song::getCreateTime);
                break;
            case 2:
                // 下载榜：按下载次数降序
                wrapper.orderByDesc(Song::getDownloadCount);
                break;
        }
        
        // 限制返回数量
        wrapper.last("LIMIT " + limit);
        
        // 执行查询
        List<Song> songs = baseMapper.selectList(wrapper);
        
        // 转换为 SongVO
        List<SongVO> songVOList = new ArrayList<>();
        for (Song song : songs) {
            // 使用 BeanUtil 拷贝基础属性
            SongVO songVO = BeanUtil.copyProperties(song, SongVO.class);
            
            // 查询分类名称
            Category category = categoryMapper.selectById(song.getCategoryId());
            if (category != null) {
                songVO.setCategoryName(category.getName());
            }
            
            // 查询歌手名称
            if (song.getArtistId() != null) {
                zhang.music.pojo.po.Artist artist = baseMapper.getArtistById(song.getArtistId());
                if (artist != null) {
                    songVO.setArtistName(artist.getName());
                }
            }
            
            songVOList.add(songVO);
        }
        
        return songVOList;
    }
}
