package zhang.music.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import zhang.music.mapper.*;

import zhang.music.pojo.dto.UserAuthDTO;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.po.User;
import zhang.music.pojo.po.UserProfile;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.UserVO;
import zhang.music.service.UserService;

import java.util.ArrayList;
import java.util.List;

import org.springframework.util.DigestUtils;

/**
 * 用户服务实现类（后台管理）
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private CommentMapper commentMapper;
    
    @Autowired
    private FavoriteMapper favoriteMapper;
    
    @Autowired
    private PlaylistMapper playlistMapper;
    
    @Autowired
    private PlayRecordMapper playRecordMapper;
    
    @Autowired
    private UserProfileMapper userProfileMapper;

    /**
     * 分页查询用户列表
     * @param queryPage 分页参数（包含页码、每页大小、搜索关键词、状态筛选）
     * @return 分页结果（包含总记录数和用户列表）
     */
    @Override
    public QueryPageVO<UserVO> getUserList(QueryPage queryPage) {
        // 从自定义 QueryPage 中提取分页参数
        Integer current = queryPage.getCurrent();
        Integer size = queryPage.getSize();
        
        // 创建 MyBatis-Plus 的 Page 对象
        Page<User> mpPage = new Page<>(current, size);
        
        // 构建查询条件
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        
        // 用户名模糊搜索
        if (queryPage.getKeyword() != null && !queryPage.getKeyword().isEmpty()) {
            wrapper.like(User::getUsername, queryPage.getKeyword());
        }
        
        // 状态筛选
        if (queryPage.getStatus() != null) {
            wrapper.eq(User::getStatus, queryPage.getStatus());
        }
        
        // 执行分页查询
        Page<User> result = baseMapper.selectPage(mpPage, wrapper);
        
        // 转换为 PageVO
        QueryPageVO<UserVO> pageVO = new QueryPageVO<>();
        pageVO.setTotal(result.getTotal());
        
        List<UserVO> records = new ArrayList<>();
        for (User user : result.getRecords()) {
            // 使用 BeanUtil 拷贝基础属性
            UserVO userVO = cn.hutool.core.bean.BeanUtil.copyProperties(user, UserVO.class);
            
            // 格式化创建时间
            if (user.getCreateTime() != null) {
                userVO.setCreateTime(LocalDateTimeUtil.format(user.getCreateTime(), "yyyy-MM-dd HH:mm:ss"));
            }
            
            records.add(userVO);
        }
        pageVO.setRecords(records);
        
        return pageVO;
    }

    /**
     * 批量设置用户状态
     * @param ids 用户 ID 列表
     * @param status 状态（0-正常，1-封禁）
     */
    @Override
    public void setUserStatus(List<Integer> ids, Integer status) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("用户 ID 不能为空");
        }
        
        // 验证状态参数
        if (status != 0 && status != 1) {
            throw new RuntimeException("无效的状态值，只能为 0 或 1");
        }
        
        // 批量更新状态
        for (Integer id : ids) {
            User user = getById(id);
            if (user == null) {
                throw new RuntimeException("用户不存在：ID=" + id);
            }
            user.setStatus(status);
            updateById(user);
        }
    }

    /**
     * 批量删除用户（级联删除关联数据）
     * 删除顺序：评论 -> 收藏 -> 歌单 -> 播放记录 -> 用户信息 -> 用户
     * @param ids 用户 ID 列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new RuntimeException("用户 ID 不能为空");
        }
        
        // 批量删除关联数据
        for (Integer id : ids) {
            // 删除评论
            LambdaQueryWrapper<zhang.music.pojo.po.Comment> commentWrapper = 
                new LambdaQueryWrapper<>();
            commentWrapper.eq(zhang.music.pojo.po.Comment::getUserId, id);
            commentMapper.delete(commentWrapper);
            
            // 删除收藏
            LambdaQueryWrapper<zhang.music.pojo.po.Favorite> favoriteWrapper = 
                new LambdaQueryWrapper<>();
            favoriteWrapper.eq(zhang.music.pojo.po.Favorite::getUserId, id);
            favoriteMapper.delete(favoriteWrapper);
            
            // 删除歌单
            LambdaQueryWrapper<zhang.music.pojo.po.Playlist> playlistWrapper = 
                new LambdaQueryWrapper<>();
            playlistWrapper.eq(zhang.music.pojo.po.Playlist::getUserId, id);
            playlistMapper.delete(playlistWrapper);
            
            // 删除播放记录
            LambdaQueryWrapper<zhang.music.pojo.po.PlayRecord> recordWrapper = 
                new LambdaQueryWrapper<>();
            recordWrapper.eq(zhang.music.pojo.po.PlayRecord::getUserId, id);
            playRecordMapper.delete(recordWrapper);
            
            // 删除用户信息
            userProfileMapper.deleteById(id);
        }
        
        // 批量删除用户
        removeByIds(ids);
    }
    
    // ==================== 用户端用户管理相关方法 ====================
    
    /**
     * 用户注册
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(UserAuthDTO dto) {
        // 检查用户名是否存在
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, dto.getUsername());
        Long count = this.count(wrapper);
        
        if (count > 0) {
            throw new RuntimeException("用户名已存在");
        }
        
        // 创建用户
        User user = new User();
        user.setUsername(dto.getUsername());
        // 密码加密（使用 MD5）
        user.setPassword(DigestUtils.md5DigestAsHex(dto.getPassword().getBytes()));
        user.setStatus(0); // 默认正常
        user.setRole(0); // 默认普通用户
        user.setCreateTime(java.time.LocalDateTime.now());
        
        save(user);
        
        // 创建用户信息记录（只设置用户ID）
        UserProfile userProfile = new UserProfile();
        userProfile.setUserId(user.getId());
        userProfileMapper.insert(userProfile);
    }
    
    /**
     * 用户名密码登录
     */
    @Override
    public User loginByUsername(String username, String password) {
        // 查询用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = this.getOne(wrapper);
        
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        
        // 验证密码
        String md5Password = DigestUtils.md5DigestAsHex(password.getBytes());
        if (!user.getPassword().equals(md5Password)) {
            throw new RuntimeException("密码错误");
        }
        
        // 检查用户状态
        if (user.getStatus() == 1) {
            throw new RuntimeException("用户已被封禁");
        }
        
        return user;
    }
    
    /**
     * 邮箱验证码登录
     */
    @Override
    public User loginByEmail(String email) {
        // 查询用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getEmail, email);
        User user = this.getOne(wrapper);
        
        if (user == null) {
            throw new RuntimeException("该邮箱未注册");
        }
        
        // 检查用户状态
        if (user.getStatus() == 1) {
            throw new RuntimeException("用户已被封禁");
        }
        
        return user;
    }
    
    /**
     * 验证邮箱是否绑定
     */
    @Override
    public void verifyEmailBound(String email) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getEmail, email);
        User user = this.getOne(wrapper);
        
        if (user == null) {
            throw new RuntimeException("该邮箱未绑定用户");
        }
    }
    
    /**
     * 绑定邮箱
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindEmail(Integer userId, String email) {
        // 检查邮箱是否已被其他用户使用
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getEmail, email).ne(User::getId, userId);
        Long count = this.count(wrapper);
        
        if (count > 0) {
            throw new RuntimeException("该邮箱已被其他用户使用");
        }
        
        // 绑定邮箱
        User user = getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        
        user.setEmail(email);
        updateById(user);
    }
    
    /**
     * 找回密码（通过邮箱重置密码）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(String email, String newPassword) {
        // 根据邮箱查询用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getEmail, email);
        User user = this.getOne(wrapper);
        
        if (user == null) {
            throw new RuntimeException("该邮箱未绑定用户");
        }
        
        // 检查用户状态
        if (user.getStatus() == 1) {
            throw new RuntimeException("用户已被封禁");
        }
        
        // 重置密码（MD5 加密）
        user.setPassword(DigestUtils.md5DigestAsHex(newPassword.getBytes()));
        updateById(user);
    }
}
