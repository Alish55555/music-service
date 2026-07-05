package zhang.music.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import zhang.music.context.BaseContext;
import zhang.music.mapper.UserProfileMapper;
import zhang.music.pojo.dto.UserProfileDTO;
import zhang.music.pojo.po.UserProfile;
import zhang.music.pojo.vo.UserProfileVO;
import zhang.music.service.UserProfileService;

import java.time.LocalDateTime;

/**
 * 用户信息服务实现类（用户端）
 */
@Service
public class UserProfileServiceImpl extends ServiceImpl<UserProfileMapper, UserProfile> implements UserProfileService {

    /**
     * 查询当前用户信息
     * @return 用户信息
     */
    @Override
    public UserProfileVO getCurrentUserProfile() {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 查询用户信息
        UserProfile userProfile = this.getById(userId);
        if (userProfile == null) {
            throw new RuntimeException("用户信息不存在");
        }
        
        // 转换为 VO
        return BeanUtil.copyProperties(userProfile, UserProfileVO.class);
    }

    /**
     * 根据用户ID查询用户信息
     * @param userId 用户ID
     * @return 用户信息
     */
    @Override
    public UserProfileVO getUserProfileById(Integer userId) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        
        // 查询用户信息
        UserProfile userProfile = this.getById(userId);
        if (userProfile == null) {
            throw new RuntimeException("用户信息不存在");
        }
        
        // 转换为 VO
        return BeanUtil.copyProperties(userProfile, UserProfileVO.class);
    }

    /**
     * 修改当前用户信息（存在则更新，不存在则插入）
     * @param dto 用户信息
     */
    @Override
    public void updateCurrentUserProfile(UserProfileDTO dto) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 查询用户信息是否存在
        UserProfile userProfile = this.getById(userId);
        
        if (userProfile == null) {
            // 不存在则创建新对象
            userProfile = BeanUtil.copyProperties(dto, UserProfile.class);
            userProfile.setUserId(userId);
            userProfile.setCreatedAt(LocalDateTime.now());
        } else {
            // 存在则更新属性
            BeanUtil.copyProperties(dto, userProfile);
        }
        
        userProfile.setUpdatedAt(LocalDateTime.now());
        this.saveOrUpdate(userProfile);
    }
}
