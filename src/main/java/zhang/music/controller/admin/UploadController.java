package zhang.music.controller.admin;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import zhang.music.pojo.vo.FileUploadVO;
import zhang.music.pojo.vo.Result;

import java.io.File;
import java.io.IOException;

/**
 * 文件上传控制器（后台管理）
 */
@Tag(name = "文件上传管理")
@RestController
@RequestMapping("/admin/file/upload")
public class UploadController {

    // 基础上传路径
    private static final String BASE_UPLOAD_PATH = System.getProperty("user.dir") + File.separator + "upload";
    
    // 图片文件大小限制：5MB
    private static final Integer IMAGE_MAX_SIZE = 5 * 1024 * 1024;
    
    // 音频文件大小限制：20MB
    private static final Integer MUSIC_MAX_SIZE = 20 * 1024 * 1024;
    
    // 歌词文件大小限制：1MB
    private static final Integer LRC_MAX_SIZE = 1 * 1024 * 1024;

    /**
     * 上传图片接口
     * POST /admin/file/upload/image
     */
    @Operation(summary = "上传图片")
    @PostMapping("/image")
    public Result<FileUploadVO> uploadImage(MultipartFile file) {
        try {
            // 校验文件
            validateImageFile(file);
            
            // 生成存储路径
            String subPath = "images";
            String fileName = generateFileName(file.getOriginalFilename());
            String fullPath = BASE_UPLOAD_PATH + File.separator + subPath + File.separator + fileName;
            
            // 创建目录
            File destFile = new File(fullPath);
            if (!destFile.getParentFile().exists()) {
                destFile.getParentFile().mkdirs();
            }
            
            // 保存文件
            file.transferTo(destFile);
            
            // 返回访问路径
            FileUploadVO vo = new FileUploadVO();
            vo.setUrl("/upload/" + subPath.replace(File.separator, "/") + "/" + fileName);
            
            return Result.success(vo);
            
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        } catch (IOException e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    /**
     * 上传音频接口
     * POST /admin/file/upload/music
     */
    @Operation(summary = "上传音频")
    @PostMapping("/music")
    public Result<FileUploadVO> uploadMusic(MultipartFile file) {
        try {
            // 校验文件
            validateMusicFile(file);
            
            // 生成存储路径
            String subPath = "mp3";
            String fileName = generateFileName(file.getOriginalFilename());
            String fullPath = BASE_UPLOAD_PATH + File.separator + subPath + File.separator + fileName;
            
            // 创建目录
            File destFile = new File(fullPath);
            if (!destFile.getParentFile().exists()) {
                destFile.getParentFile().mkdirs();
            }
            
            // 保存文件
            file.transferTo(destFile);
            
            // 返回访问路径
            FileUploadVO vo = new FileUploadVO();
            vo.setUrl("/upload/" + subPath.replace(File.separator, "/") + "/" + fileName);
            
            return Result.success(vo);
            
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        } catch (IOException e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    /**
     * 上传歌词接口
     * POST /admin/file/upload/lrc
     */
    @Operation(summary = "上传歌词")
    @PostMapping("/lrc")
    public Result<FileUploadVO> uploadLrc(MultipartFile file) {
        try {
            // 校验文件
            validateLrcFile(file);
            
            // 生成存储路径
            String subPath = "lrc";
            String fileName = generateFileName(file.getOriginalFilename());
            String fullPath = BASE_UPLOAD_PATH + File.separator + subPath + File.separator + fileName;
            
            // 创建目录
            File destFile = new File(fullPath);
            if (!destFile.getParentFile().exists()) {
                destFile.getParentFile().mkdirs();
            }
            
            // 保存文件
            file.transferTo(destFile);
            
            // 返回访问路径
            FileUploadVO vo = new FileUploadVO();
            vo.setUrl("/upload/" + subPath.replace(File.separator, "/") + "/" + fileName);
            
            return Result.success(vo);
            
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        } catch (IOException e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    /**
     * 校验图片文件
     */
    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请上传文件");
        }
        
        // 检查文件大小
        if (file.getSize() > IMAGE_MAX_SIZE) {
            throw new IllegalArgumentException("图片大小不能超过 5MB");
        }
        
        // 检查文件格式
        String extension = FileUtil.extName(file.getOriginalFilename());
        if (extension == null || !extension.toLowerCase().matches("jpg|jpeg|png")) {
            throw new IllegalArgumentException("仅支持 jpg、jpeg、png 格式的图片");
        }
    }

    /**
     * 校验音频文件
     */
    private void validateMusicFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请上传文件");
        }
        
        // 检查文件大小
        if (file.getSize() > MUSIC_MAX_SIZE) {
            throw new IllegalArgumentException("音频大小不能超过 20MB");
        }
        
        // 检查文件格式
        String extension = FileUtil.extName(file.getOriginalFilename());
        if (extension == null || !extension.toLowerCase().equals("mp3")) {
            throw new IllegalArgumentException("仅支持 mp3 格式的音频");
        }
    }

    /**
     * 校验歌词文件
     */
    private void validateLrcFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请上传文件");
        }
        
        // 检查文件大小
        if (file.getSize() > LRC_MAX_SIZE) {
            throw new IllegalArgumentException("歌词大小不能超过 1MB");
        }
        
        // 检查文件格式
        String extension = FileUtil.extName(file.getOriginalFilename());
        if (extension == null || !extension.toLowerCase().equals("lrc")) {
            throw new IllegalArgumentException("仅支持 lrc 格式的歌词文件");
        }
    }

    /**
     * 生成唯一文件名
     */
    private String generateFileName(String originalFilename) {
        String extension = FileUtil.extName(originalFilename);
        return IdUtil.fastSimpleUUID() + "_" + System.currentTimeMillis() + "." + extension;
    }
}
