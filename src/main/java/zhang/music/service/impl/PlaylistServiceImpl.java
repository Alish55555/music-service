package zhang.music.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import zhang.music.context.BaseContext;
import zhang.music.mapper.PlaylistMapper;
import zhang.music.mapper.PlaylistSongMapper;
import zhang.music.mapper.SongMapper;
import zhang.music.mapper.UserMapper;
import zhang.music.mapper.ArtistMapper;
import zhang.music.mapper.CategoryMapper;
import zhang.music.pojo.dto.PlaylistDTO;
import zhang.music.pojo.po.*;
import zhang.music.pojo.vo.PlaylistVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.PlaylistService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 歌单服务实现类（后台管理）
 */
@Service
public class PlaylistServiceImpl extends ServiceImpl<PlaylistMapper, Playlist> implements PlaylistService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String PLAYLIST_TOP20_KEY = "user:playlist:top20";

    @Autowired
    private PlaylistSongMapper playlistSongMapper;
    
    @Autowired
    private UserMapper userMapper;
    
    @Autowired
    private SongMapper songMapper;
    
    @Autowired
    private ArtistMapper artistMapper;
    
    @Autowired
    private CategoryMapper categoryMapper;

    @Override
    public QueryPageVO<PlaylistVO> PageQuery(QueryPage queryPage) {
        // 创建 MyBatis-Plus 的 Page 对象
        Integer current = queryPage.getCurrent() != null ? queryPage.getCurrent() : 1;
        Integer size = queryPage.getSize() != null ? queryPage.getSize() : 10;
        Page<Playlist> mpPage = new Page<>(current, size);
        
        // 构建查询条件
        LambdaQueryWrapper<Playlist> wrapper = new LambdaQueryWrapper<>();
        
        // 歌单名称模糊搜索
        if (queryPage.getKeyword() != null && !queryPage.getKeyword().isEmpty()) {
            wrapper.like(Playlist::getName, queryPage.getKeyword());
        }
        
        // 状态筛选
        if (queryPage.getStatus() != null) {
            wrapper.eq(Playlist::getStatus, queryPage.getStatus());
        }
        
        // 分类筛选
        if (queryPage.getCategoryId() != null) {
            wrapper.eq(Playlist::getCategoryId, queryPage.getCategoryId());
        }
        
        // 执行分页查询
        Page<Playlist> result = baseMapper.selectPage(mpPage, wrapper);
        
        // 转换为 PageVO 并统计每个歌单的歌曲数量
        QueryPageVO<PlaylistVO> pageVO = new QueryPageVO<>();
        pageVO.setTotal(result.getTotal());
        
        List<PlaylistVO> records = new ArrayList<>();
        for (Playlist playlist : result.getRecords()) {
            // 使用 BeanUtil 拷贝基础属性
            PlaylistVO playlistVO = BeanUtil.copyProperties(playlist, PlaylistVO.class);
            
            // 根据创建人 ID 查询创建人姓名
            User user = userMapper.selectById(playlist.getUserId());
            if (user != null) {
                playlistVO.setCreatorName(user.getUsername());
            }
            
            // 根据分类 ID 查询分类名称
            if (playlist.getCategoryId() != null) {
                Category category = categoryMapper.selectById(playlist.getCategoryId());
                if (category != null) {
                    playlistVO.setCategoryName(category.getName());
                }
            }
            
            // 统计该歌单下所有歌曲数量（管理端不过滤状态）
            LambdaQueryWrapper<PlaylistSong> songWrapper = new LambdaQueryWrapper<>();
            songWrapper.eq(PlaylistSong::getPlaylistId, playlist.getId());
            Integer songCount = Math.toIntExact(playlistSongMapper.selectCount(songWrapper));
            playlistVO.setSongCount(songCount);
            
            records.add(playlistVO);
        }
        pageVO.setRecords(records);
        
        return pageVO;
    }

    @Override
    public List<SongVO> getSongsByPlaylistId(Integer playlistId) {
        // 1. 查询歌单与歌曲的关联关系
        LambdaQueryWrapper<PlaylistSong> psWrapper = new LambdaQueryWrapper<>();
        psWrapper.eq(PlaylistSong::getPlaylistId, playlistId);
        List<PlaylistSong> playlistSongs = playlistSongMapper.selectList(psWrapper);
        
        // 2. 根据关联关系查询所有启用中的歌曲详情
        List<SongVO> songVOList = new ArrayList<>();
        for (PlaylistSong ps : playlistSongs) {
            Song song = songMapper.selectById(ps.getSongId());
            // 只返回启用中的歌曲（status=1）
            if (song != null && song.getStatus() == 1) {
                // 使用 BeanUtil 拷贝基础属性
                SongVO songVO = BeanUtil.copyProperties(song, SongVO.class);
                
                // 根据 artistId 查询歌手名称
                if (song.getArtistId() != null) {
                    Artist artist = artistMapper.selectById(song.getArtistId());
                    if (artist != null) {
                        songVO.setArtistName(artist.getName());
                    }
                }
                
                // 根据 categoryId 查询分类名称
                if (song.getCategoryId() != null) {
                    Category category = categoryMapper.selectById(song.getCategoryId());
                    if (category != null) {
                        songVO.setCategoryName(category.getName());
                    }
                }
                
                songVOList.add(songVO);
            }
        }
        
        return songVOList;
    }

    @Override
    public Integer addPlaylist(PlaylistDTO playlistDTO, Integer status) {
        // 从拦截器中获取当前用户 ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 检查同一用户是否已存在同名歌单
        LambdaQueryWrapper<Playlist> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Playlist::getUserId, userId)
               .eq(Playlist::getName, playlistDTO.getName());
        Long count = this.count(wrapper);
        
        if (count > 0) {
            throw new RuntimeException("该用户已存在同名歌单");
        }
        
        // 创建并保存歌单
        Playlist playlist = new Playlist();
        BeanUtil.copyProperties(playlistDTO, playlist);
        playlist.setUserId(userId); // 设置创建用户 ID
        playlist.setPlayCount(0); // 初始播放次数为 0
        playlist.setStatus(status); // 设置前端传入的状态
        playlist.setCreateTime(LocalDateTime.now());
        
        // 保存歌单
        this.save(playlist);
        
        // 清除该用户的“我的歌单”缓存
        redisTemplate.delete("user:playlist:my:user" + userId);
        
        // 返回新插入的歌单ID
        return playlist.getId();
    }

    @Override
    public void updatePlaylist(PlaylistDTO playlistDTO) {
        // 检查 ID 是否存在
        Playlist oldPlaylist = this.getById(playlistDTO.getId());
        if (oldPlaylist == null) {
            throw new RuntimeException("歌单不存在");
        }
        
        // 如果修改了名称，检查新名称是否与其他歌单重复
        if (!oldPlaylist.getName().equals(playlistDTO.getName())) {
            LambdaQueryWrapper<Playlist> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Playlist::getName, playlistDTO.getName())
                   .ne(Playlist::getId, playlistDTO.getId());
            Long count = this.count(wrapper);
            
            if (count > 0) {
                throw new RuntimeException("歌单名称已存在");
            }
        }
        
        // 更新歌单
        Playlist playlist = new Playlist();
        BeanUtil.copyProperties(playlistDTO, playlist);
        this.updateById(playlist);
        
        // 清除该用户的“我的歌单”缓存
        redisTemplate.delete("user:playlist:my:user" + oldPlaylist.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("请选择要删除的歌单");
        }
        
        // 记录需要清除缓存的用户ID（去重）
        java.util.Set<Integer> userIds = new java.util.HashSet<>();
        
        // 删除每个歌单及其关联的歌曲关系
        for (Integer id : ids) {
            // 检查歌单是否存在
            Playlist playlist = this.getById(id);
            if (playlist == null) {
                throw new RuntimeException("歌单不存在：ID=" + id);
            }
            
            userIds.add(playlist.getUserId());
            
            // 删除歌单中的歌曲关系
            LambdaQueryWrapper<PlaylistSong> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(PlaylistSong::getPlaylistId, id);
            playlistSongMapper.delete(wrapper);
            
            // 删除歌单
            this.removeById(id);
        }
        
        // 批量清除相关用户的缓存
        for (Integer userId : userIds) {
            redisTemplate.delete("user:playlist:my:user" + userId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(List<Integer> ids, Integer status) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("请选择要操作的歌单");
        }
        
        // 验证状态参数
        if (status != 0 && status != 1) {
            throw new RuntimeException("无效的状态值，只能为 0 或 1");
        }
        
        // 批量更新状态
        for (Integer id : ids) {
            Playlist playlist = this.getById(id);
            if (playlist == null) {
                throw new RuntimeException("歌单不存在：ID=" + id);
            }
            
            playlist.setStatus(status);
            this.updateById(playlist);
        }
        
        // 清除缓存
        redisTemplate.delete(PLAYLIST_TOP20_KEY);
    }

    /**
     * 根据播放量和启用状态查询前 20 名热门歌单
     * @param status 歌单状态（0-下架，1-上架）
     * @return 热门歌单列表
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<PlaylistVO> getTop20ByPlayCountAndStatus(Integer status) {
        // 先从缓存中获取
        List<PlaylistVO> cachedList = (List<PlaylistVO>) redisTemplate.opsForValue().get(PLAYLIST_TOP20_KEY);
        if (cachedList != null && !cachedList.isEmpty()) {
            return cachedList;
        }
        
        // 缓存不存在，查询数据库
        LambdaQueryWrapper<Playlist> wrapper = new LambdaQueryWrapper<>();
        
        // 状态筛选
        wrapper.eq(Playlist::getStatus, status);
        
        // 按播放量倒序排序，取前 20 条
        wrapper.orderByDesc(Playlist::getPlayCount);
        wrapper.last("LIMIT 20");
        
        // 执行查询
        List<Playlist> playlists = baseMapper.selectList(wrapper);
        
        // 转换为 PlaylistVO
        List<PlaylistVO> playlistVOList = new ArrayList<>();
        for (Playlist playlist : playlists) {
            // 使用 BeanUtil 拷贝基础属性
            PlaylistVO playlistVO = BeanUtil.copyProperties(playlist, PlaylistVO.class);
            
            // 根据创建人 ID 查询创建人姓名
            User user = userMapper.selectById(playlist.getUserId());
            if (user != null) {
                playlistVO.setCreatorName(user.getUsername());
            }
            
            // 根据分类 ID 查询分类名称
            if (playlist.getCategoryId() != null) {
                Category category = categoryMapper.selectById(playlist.getCategoryId());
                if (category != null) {
                    playlistVO.setCategoryName(category.getName());
                }
            }
            
            // 统计该歌单下启用中的歌曲数量
            LambdaQueryWrapper<PlaylistSong> songWrapper = new LambdaQueryWrapper<>();
            songWrapper.eq(PlaylistSong::getPlaylistId, playlist.getId());
            List<PlaylistSong> playlistSongs = playlistSongMapper.selectList(songWrapper);
            
            // 过滤出启用中的歌曲
            Integer enabledCount = Math.toIntExact(playlistSongs.stream()
                    .map(PlaylistSong::getSongId)
                    .map(songMapper::selectById)
                    .filter(song -> song != null && song.getStatus() == 1)
                    .count());
            playlistVO.setSongCount(enabledCount);
            
            // 查询该歌单下第一首启用中的歌曲封面
            Song firstSong = getFirstEnabledSongCover(playlist.getId());
            if (firstSong != null) {
                playlistVO.setCover(firstSong.getCover());
            }
            
            playlistVOList.add(playlistVO);
        }
        
        // 存入缓存，设置5分钟过期时间
        if (playlistVOList != null && !playlistVOList.isEmpty()) {
            redisTemplate.opsForValue().set(PLAYLIST_TOP20_KEY, playlistVOList, 5, TimeUnit.MINUTES);
        }
        
        return playlistVOList;
    }

    /**
     * 查询当前用户所有歌单
     * @return 歌单列表
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<PlaylistVO> getMyPlaylists() {
        // 从拦截器中获取当前用户 ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 先从缓存中获取
        String cacheKey = "user:playlist:my:user" + userId;
        List<PlaylistVO> cachedList = (List<PlaylistVO>) redisTemplate.opsForValue().get(cacheKey);
        if (cachedList != null && !cachedList.isEmpty()) {
            return cachedList;
        }
        
        // 构建查询条件：查询当前用户的所有歌单
        LambdaQueryWrapper<Playlist> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Playlist::getUserId, userId)
               .orderByDesc(Playlist::getCreateTime);
        
        // 执行查询
        List<Playlist> playlists = baseMapper.selectList(wrapper);
        
        // 转换为 VO
        List<PlaylistVO> records = new ArrayList<>();
        for (Playlist playlist : playlists) {
            // 使用 BeanUtil 拷贝基础属性
            PlaylistVO playlistVO = BeanUtil.copyProperties(playlist, PlaylistVO.class);
            
            // 查询创建人名称
            User user = userMapper.selectById(playlist.getUserId());
            if (user != null) {
                playlistVO.setCreatorName(user.getUsername());
            }
            
            // 根据分类 ID 查询分类名称
            if (playlist.getCategoryId() != null) {
                Category category = categoryMapper.selectById(playlist.getCategoryId());
                if (category != null) {
                    playlistVO.setCategoryName(category.getName());
                }
            }
            
            // 统计该歌单下启用中的歌曲数量
            LambdaQueryWrapper<PlaylistSong> songWrapper = new LambdaQueryWrapper<>();
            songWrapper.eq(PlaylistSong::getPlaylistId, playlist.getId());
            List<PlaylistSong> playlistSongs = playlistSongMapper.selectList(songWrapper);
            
            // 过滤出启用中的歌曲
            Integer enabledCount = Math.toIntExact(playlistSongs.stream()
                    .map(PlaylistSong::getSongId)
                    .map(songMapper::selectById)
                    .filter(song -> song != null && song.getStatus() == 1)
                    .count());
            playlistVO.setSongCount(enabledCount);
            
            // 查询该歌单下第一首启用中的歌曲封面
            Song firstSong = getFirstEnabledSongCover(playlist.getId());
            if (firstSong != null) {
                playlistVO.setCover(firstSong.getCover());
            }
            
            records.add(playlistVO);
        }
        
        // 存入缓存，设置5分钟过期时间
        if (records != null && !records.isEmpty()) {
            redisTemplate.opsForValue().set(cacheKey, records, 5, TimeUnit.MINUTES);
        }
        
        return records;
    }

    /**
     * 查询歌单下第一首启用中的歌曲
     * @param playlistId 歌单 ID
     * @return 歌曲对象（仅包含封面信息）
     */
    private Song getFirstEnabledSongCover(Integer playlistId) {
        // 查询该歌单下的所有歌曲关联
        LambdaQueryWrapper<PlaylistSong> psWrapper = new LambdaQueryWrapper<>();
        psWrapper.eq(PlaylistSong::getPlaylistId, playlistId)
                 .orderByAsc(PlaylistSong::getId);
        
        List<PlaylistSong> playlistSongs = playlistSongMapper.selectList(psWrapper);
        
        if (playlistSongs.isEmpty()) {
            return null;
        }
        
        // 遍历歌曲关联，找到第一首启用中的歌曲
        for (PlaylistSong ps : playlistSongs) {
            Song song = songMapper.selectById(ps.getSongId());
            if (song != null && song.getStatus() == 1) {
                return song;  // 返回第一首启用中的歌曲
            }
        }
        
        return null;  // 没有启用中的歌曲
    }
    
    /**
     * 添加歌曲到歌单
     * @param playlistId 歌单ID
     * @param songId 歌曲ID
     */
    @Override
    @Transactional
    public void addSongToPlaylist(Integer playlistId, Integer songId) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 检查歌单是否存在且属于当前用户
        Playlist playlist = this.getById(playlistId);
        if (playlist == null) {
            throw new RuntimeException("歌单不存在");
        }
        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作该歌单");
        }
        
        // 检查歌曲是否存在且已上架
        Song song = songMapper.selectById(songId);
        if (song == null) {
            throw new RuntimeException("歌曲不存在");
        }
        if (song.getStatus() != 1) {
            throw new RuntimeException("歌曲已下架，无法添加");
        }
        
        // 检查是否已经添加过该歌曲
        LambdaQueryWrapper<PlaylistSong> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlaylistSong::getPlaylistId, playlistId)
               .eq(PlaylistSong::getSongId, songId);
        Long count = playlistSongMapper.selectCount(wrapper);
        
        if (count > 0) {
            throw new RuntimeException("该歌曲已在歌单中");
        }
        
        // 添加歌曲到歌单
        PlaylistSong playlistSong = new PlaylistSong();
        playlistSong.setPlaylistId(playlistId);
        playlistSong.setSongId(songId);
        playlistSongMapper.insert(playlistSong);
    }
    
    /**
     * 从歌单移除歌曲
     * @param playlistId 歌单ID
     * @param songId 歌曲ID
     */
    @Override
    @Transactional
    public void removeSongFromPlaylist(Integer playlistId, Integer songId) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 检查歌单是否存在且属于当前用户
        Playlist playlist = this.getById(playlistId);
        if (playlist == null) {
            throw new RuntimeException("歌单不存在");
        }
        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作该歌单");
        }
        
        // 删除歌单与歌曲的关联关系
        LambdaQueryWrapper<PlaylistSong> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlaylistSong::getPlaylistId, playlistId)
               .eq(PlaylistSong::getSongId, songId);
        playlistSongMapper.delete(wrapper);
    }
    
    /**
     * 根据分类ID查询歌单列表（只返回上架的歌单）
     * @param categoryId 分类ID，如果为null则返回所有分类的歌单
     * @return 歌单列表
     */
    @Override
    public List<PlaylistVO> getPlaylistsByCategoryId(Integer categoryId) {
        // 构建查询条件：只查询上架的歌单（status=1）
        LambdaQueryWrapper<Playlist> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Playlist::getStatus, 1); // 只返回上架的歌单
        
        // 如果提供了分类ID，则按分类筛选
        if (categoryId != null) {
            wrapper.eq(Playlist::getCategoryId, categoryId);
        }
        
        // 按播放量倒序排列
        wrapper.orderByDesc(Playlist::getPlayCount);
        
        // 执行查询
        List<Playlist> playlists = baseMapper.selectList(wrapper);
        
        // 转换为 PlaylistVO
        List<PlaylistVO> playlistVOList = new ArrayList<>();
        for (Playlist playlist : playlists) {
            // 使用 BeanUtil 拷贝基础属性
            PlaylistVO playlistVO = BeanUtil.copyProperties(playlist, PlaylistVO.class);
            
            // 根据创建人 ID 查询创建人姓名
            User user = userMapper.selectById(playlist.getUserId());
            if (user != null) {
                playlistVO.setCreatorName(user.getUsername());
            }
            
            // 根据分类 ID 查询分类名称
            if (playlist.getCategoryId() != null) {
                Category category = categoryMapper.selectById(playlist.getCategoryId());
                if (category != null) {
                    playlistVO.setCategoryName(category.getName());
                }
            }
            
            // 统计该歌单下启用中的歌曲数量
            LambdaQueryWrapper<PlaylistSong> songWrapper = new LambdaQueryWrapper<>();
            songWrapper.eq(PlaylistSong::getPlaylistId, playlist.getId());
            List<PlaylistSong> playlistSongs = playlistSongMapper.selectList(songWrapper);
            
            // 过滤出启用中的歌曲
            Integer enabledCount = Math.toIntExact(playlistSongs.stream()
                    .map(PlaylistSong::getSongId)
                    .map(songMapper::selectById)
                    .filter(song -> song != null && song.getStatus() == 1)
                    .count());
            playlistVO.setSongCount(enabledCount);
            
            // 查询该歌单下第一首启用中的歌曲封面
            Song firstSong = getFirstEnabledSongCover(playlist.getId());
            if (firstSong != null) {
                playlistVO.setCover(firstSong.getCover());
            }
            
            playlistVOList.add(playlistVO);
        }
        
        return playlistVOList;
    }
}
