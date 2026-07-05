package zhang.music.pojo.dto;

import lombok.Data;
import java.time.LocalDate;

/**
 * 用户信息 DTO 类
 */
@Data
public class UserProfileDTO {
    
    /**
     * 昵称
     */
    private String nickname;
    
    /**
     * 头像URL
     */
    private String avatar;
    
    /**
     * 地区（如：河南省驻马店市）
     */
    private String region;
    
    /**
     * 性别（0-男，1-女）
     */
    private Integer gender;
    
    /**
     * 个人简介
     */
    private String bio;
    
    /**
     * 生日（格式：YYYY-MM-DD）
     */
    private LocalDate birthday;
}
