package zhang.music.service;

import com.baomidou.mybatisplus.extension.service.IService;
import zhang.music.pojo.dto.UserProfileDTO;
import zhang.music.pojo.po.UserProfile;
import zhang.music.pojo.vo.UserProfileVO;

/**
 * 用户信息服务接口（用户端）
 */
public interface UserProfileService extends IService<UserProfile> {
    
    /**
     * 查询当前用户信息
     * @return 用户信息
     */
    UserProfileVO getCurrentUserProfile();
    
    /**
     * 根据用户ID查询用户信息
     * @param userId 用户ID
     * @return 用户信息
     */
    UserProfileVO getUserProfileById(Integer userId);
    
    /**
     * 修改当前用户信息
     * @param dto 用户信息
     */
    void updateCurrentUserProfile(UserProfileDTO dto);
}
