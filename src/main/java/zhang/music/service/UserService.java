package zhang.music.service;


import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.dto.UserAuthDTO;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.po.User;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.UserVO;
import java.util.List;

/**
 * 用户服务接口（后台管理）
 */
public interface UserService extends IService<User> {
    
    /**
     * 分页查询用户列表
     */
    QueryPageVO<UserVO> getUserList(QueryPage page);
    
    /**
     * 批量设置用户状态
     */
    void setUserStatus(List<Integer> ids, Integer status);
    
    /**
     * 批量删除用户（级联删除）
     */
    void deleteUser(List<Integer> ids);
    
    // ==================== 用户认证相关方法 ====================
    
    /**
     * 用户注册
     */
    void register(UserAuthDTO dto);
    
    /**
     * 用户名密码登录
     */
    User loginByUsername(String username, String password);
    
    /**
     * 邮箱验证码登录
     */
    User loginByEmail(String email);
    
    /**
     * 验证邮箱是否绑定
     */
    void verifyEmailBound(String email);
    
    /**
     * 绑定邮箱
     */
    void bindEmail(Integer userId, String email);
    
    /**
     * 找回密码（通过邮箱重置密码）
     */
    void resetPassword(String email, String newPassword);
}
