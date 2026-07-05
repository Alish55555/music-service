package zhang.music.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import zhang.music.context.BaseContext;
import zhang.music.mapper.ArtistMapper;
import zhang.music.mapper.CategoryMapper;
import zhang.music.mapper.FavoriteMapper;
import zhang.music.mapper.SongMapper;
import zhang.music.pojo.po.*;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.FavoriteService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 喜欢服务实现类（用户端）
 */
@Service
@Slf4j
public class FavoriteServiceImpl extends ServiceImpl<FavoriteMapper, Favorite> implements FavoriteService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    @Autowired
    private SongMapper songMapper;
    
    @Autowired
    private CategoryMapper categoryMapper;
    
    @Autowired
    private ArtistMapper artistMapper;

    private static final String FAVORITE_KEY_PREFIX = "user:song:favorite:";

    /**
     * 切换喜欢状态（喜欢/取消喜欢）
     * @param songId 歌曲ID
     * @return true-已喜欢，false-已取消喜欢
     */
    @Override
    @Transactional
    public Boolean toggleFavorite(Integer songId) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 检查歌曲是否存在且已上架
        Song song = songMapper.selectById(songId);
        if (song == null) {
            throw new RuntimeException("歌曲不存在");
        }
        if (song.getStatus() != 1) {
            throw new RuntimeException("歌曲已下架");
        }
        
        // 查询是否已喜欢
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId)
               .eq(Favorite::getSongId, songId);
        Favorite favorite = this.getOne(wrapper);
        
        String cacheKey = FAVORITE_KEY_PREFIX + "user" + userId + ":song" + songId;
        
        if (favorite != null) {
            // 已喜欢，取消喜欢
            this.remove(wrapper);
            // 清除缓存
            redisTemplate.delete(cacheKey);
            log.info("取消喜欢：userId={}, songId={}", userId, songId);
            return false;
        } else {
            // 未喜欢，添加喜欢
            Favorite newFavorite = new Favorite();
            newFavorite.setUserId(userId);
            newFavorite.setSongId(songId);
            newFavorite.setCreateTime(LocalDateTime.now());
            this.save(newFavorite);
            // 写入缓存，设置30天过期
            redisTemplate.opsForValue().set(cacheKey, true, 30, TimeUnit.DAYS);
            log.info("添加喜欢：userId={}, songId={}", userId, songId);
            return true;
        }
    }

    /**
     * 检查歌曲是否已喜欢
     * @param songId 歌曲ID
     * @return true-已喜欢，false-未喜欢
     */
    @Override
    public Boolean isFavorite(Integer songId) {
        Integer userId = BaseContext.getCurrentId();

        // 先从缓存中获取
        String cacheKey = FAVORITE_KEY_PREFIX + "user" + userId + ":song" + songId;
        Boolean cachedResult = (Boolean) redisTemplate.opsForValue().get(cacheKey);
        if (cachedResult != null) {
            return cachedResult;
        }
        
        // 缓存不存在，查询数据库
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId)
               .eq(Favorite::getSongId, songId);
        Long count = this.count(wrapper);
        
        boolean isFavorite = count > 0;
        // 写入缓存，设置30分钟过期
        redisTemplate.opsForValue().set(cacheKey, isFavorite, 30, TimeUnit.MINUTES);
        
        log.info("查询数据库：userId={}, songId={}, isFavorite={}", userId, songId, isFavorite);
        return isFavorite;
    }

    /**
     * 查询我喜欢的歌曲列表
     * @return 歌曲列表
     */
    @Override
    public List<SongVO> getMyFavorites() {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 查询用户的所有喜欢记录
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId)
               .orderByDesc(Favorite::getCreateTime);
        List<Favorite> favorites = this.list(wrapper);
        
        // 获取所有喜欢的歌曲ID
        List<Integer> songIds = favorites.stream()
                .map(Favorite::getSongId)
                .collect(Collectors.toList());
        
        // 批量查询歌曲信息（只查询已上架的歌曲）
        List<SongVO> records = new ArrayList<>();
        if (!songIds.isEmpty()) {
            LambdaQueryWrapper<Song> songWrapper = new LambdaQueryWrapper<>();
            songWrapper.in(Song::getId, songIds)
                       .eq(Song::getStatus, 1);
            List<Song> songs = songMapper.selectList(songWrapper);
            
            // 转换为 SongVO 并填充关联信息
            for (Song song : songs) {
                SongVO songVO = BeanUtil.copyProperties(song, SongVO.class);
                
                // 查询分类名称
                if (song.getCategoryId() != null) {
                    Category category = categoryMapper.selectById(song.getCategoryId());
                    if (category != null) {
                        songVO.setCategoryName(category.getName());
                    }
                }
                
                // 查询歌手名称
                if (song.getArtistId() != null) {
                    Artist artist = artistMapper.selectById(song.getArtistId());
                    if (artist != null) {
                        songVO.setArtistName(artist.getName());
                    }
                }
                
                records.add(songVO);
            }
        }
        
        return records;
    }
}
