package zhang.music.pojo.dto;

import lombok.Data;

/**
 * 用户认证 DTO（注册、登录、绑定邮箱）
 */
@Data
public class UserAuthDTO {
    
    /**
     * 用户名（注册、登录时需要）
     */
    private String username;
    
    /**
     * 密码（注册、登录时需要）
     */
    private String password;
}
