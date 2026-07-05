package zhang.music.pojo.vo;

import lombok.Data;

/**
 * 文件上传返回结果 VO
 */
@Data
public class FileUploadVO {
    
    /**
     * 文件访问路径
     */
    private String url;
    
    /**
     * 音频时长（秒），仅音频上传时返回
     */
    private Integer duration;
}
