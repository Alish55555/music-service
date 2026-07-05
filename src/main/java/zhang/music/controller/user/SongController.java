package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.mapper.SongMapper;
import zhang.music.pojo.dto.SongDTO;
import zhang.music.pojo.po.Artist;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.pojo.vo.SongDownloadVO;
import zhang.music.pojo.vo.SongVO;
import zhang.music.service.SongService;

import java.util.List;

/**
 * 歌曲管理控制器（后台管理）
 */
@Tag(name = "歌曲管理")
@RestController("userSongController")
@RequestMapping("/user/song")
public class SongController {

    @Autowired
    private SongService songService;
    
    @Autowired
    private SongMapper songMapper;

    /**
     * 查询热门歌曲 TOP20（按播放量排序）
     * GET /user/song/top20?status=1
     */
    @Operation(summary = "查询热门歌曲 TOP20")
    @GetMapping("/top20")
    public Result<List<SongVO>> getTop20Songs(@RequestParam(defaultValue = "1") Integer status) {
        List<SongVO> songs = songService.getTop20ByPlayCountAndStatus(status);
        return Result.success(songs);
    }
    
    /**
     * 查询排行榜（热歌榜、新歌榜、下载榜）
     * GET /user/song/chart?type=0&limit=10
     * type: 0-热歌榜（播放量），1-新歌榜（创建时间），2-下载榜（下载次数）
     * limit: 返回数量，默认10
     */
    @Operation(summary = "查询排行榜")
    @GetMapping("/chart")
    public Result<List<SongVO>> getChart(@RequestParam Integer type, 
                                         @RequestParam(required = false, defaultValue = "10") Integer limit) {
        List<SongVO> songs = songService.getChartByType(type, limit);
        return Result.success(songs);
    }
    
    /**
     * 根据歌手ID查询该歌手的全部歌曲
     * GET /user/song/artist/{artistId}
     */
    @Operation(summary = "根据歌手ID查询该歌手的全部歌曲")
    @GetMapping("/artist/{artistId}")
    public Result<List<SongVO>> getSongsByArtistId(@PathVariable Integer artistId) {
        List<SongVO> songs = songService.getSongsByArtistId(artistId);
        return Result.success(songs);
    }
    
    /**
     * 下载歌曲
     * POST /user/song/download/{songId}
     */
    @Operation(summary = "下载歌曲")
    @PostMapping("/download/{songId}")
    public Result<SongDownloadVO> downloadSong(@PathVariable Integer songId) {
        // 增加下载次数
        songService.incrementDownloadCount(songId);
        
        // 获取歌曲信息
        zhang.music.pojo.po.Song song = songService.getById(songId);
        if (song == null) {
            return Result.error("歌曲不存在");
        }
        
        // 查询歌手名称
        String artistName = "";
        if (song.getArtistId() != null) {
            Artist artist = songMapper.getArtistById(song.getArtistId());
            if (artist != null) {
                artistName = artist.getName();
            }
        }
        
        // 构建返回对象
        SongDownloadVO downloadVO = new SongDownloadVO();
        downloadVO.setUrl(song.getUrl());
        
        // 生成文件名：歌曲名-歌手名.mp3
        String fileName = song.getName() + "-" + artistName + ".mp3";
        downloadVO.setFileName(fileName);
        
        return Result.success(downloadVO);
    }
}
