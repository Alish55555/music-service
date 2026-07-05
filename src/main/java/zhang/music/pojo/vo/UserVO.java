package zhang.music.pojo.vo;

import lombok.Data;

/**
 * 用户 VO 类
 */
@Data
public class UserVO {
    /**
     * 用户ID
     */
    private Integer id;
    
    /**
     * 用户名
     */
    private String username;
    
    /**
     * 邮箱
     */
    private String email;
    
    /**
     * 状态：0-正常，1-封禁
     */
    private Integer status;
    
    /**
     * 角色：0-普通用户，1-管理员
     */
    private Integer role;
    
    /**
     * 创建时间
     */
    private String createTime;
}
