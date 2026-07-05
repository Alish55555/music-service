package zhang.music;

import org.junit.jupiter.api.Test;
    import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import zhang.music.mapper.UserMapper;
import zhang.music.mapper.UserProfileMapper;
import zhang.music.pojo.po.User;
import zhang.music.pojo.po.UserProfile;
import zhang.music.util.JwtUtil;

import org.springframework.util.DigestUtils;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@SpringBootTest
class MusicApplicationTests {

    @Autowired
    private UserMapper userMapper;
    
    @Autowired
    private UserProfileMapper userProfileMapper;
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Test
    void contextLoads() {
    }
    
    /**
     * 生成1000个测试用户及其Token，用于高并发测试
     */
    @Test
    void generateTestTokens() {
        System.out.println("开始生成1000个测试用户Token...");
        
        int userCount = 1000;
        List<String> tokens = new ArrayList<>();
        String password = "123456"; // 统一密码
        
        for (int i = 1; i <= userCount; i++) {
            String username = "test_user_" + i;
            String email = "test" + i + "@test.com";
            
            try {
                // 检查用户是否已存在
                User existingUser = userMapper.selectOne(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User>()
                        .eq(User::getUsername, username)
                );
                
                User user;
                if (existingUser != null) {
                    // 用户已存在，直接使用
                    user = existingUser;
                    System.out.println("用户已存在: " + username + " (ID: " + user.getId() + ")");
                } else {
                    // 创建新用户
                    user = new User();
                    user.setUsername(username);
                    // MD5加密密码
                    String md5Password = DigestUtils.md5DigestAsHex(password.getBytes());
                    user.setPassword(md5Password);
                    user.setEmail(email);
                    user.setStatus(0); // 正常状态
                    user.setRole(0);   // 普通用户
                    user.setCreateTime(LocalDateTime.now());
                    
                    userMapper.insert(user);
                    
                    // 创建用户信息记录
                    UserProfile userProfile = new UserProfile();
                    userProfile.setUserId(user.getId());
                    userProfile.setNickname("测试用户" + i);
                    userProfileMapper.insert(userProfile);
                    
                    System.out.println("创建用户: " + username + " (ID: " + user.getId() + ")");
                }
                
                // 生成JWT Token
                String token = JwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
                
                // 存储到Redis（1小时过期）
                String redisKey = "user:token:" + user.getId();
                redisTemplate.opsForValue().set(redisKey, token, 1, TimeUnit.DAYS);
                
                tokens.add(token);
                
                // 每100个用户输出一次进度
                if (i % 100 == 0) {
                    System.out.println("进度: " + i + "/" + userCount);
                }
                
            } catch (Exception e) {
                System.err.println("处理用户 " + username + " 时出错: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        // 将Token写入CSV文件（JMeter格式）
        String csvFilePath = "jmeter_tokens.csv";
        try (FileWriter writer = new FileWriter(csvFilePath, StandardCharsets.UTF_8)) {
            // 写入CSV表头
            writer.write("userId,username,token\n");
            
            // 写入数据行
            for (int i = 0; i < tokens.size(); i++) {
                // 从token中解析用户信息
                Integer userId = JwtUtil.getUserIdFromToken(tokens.get(i));
                String username = JwtUtil.getUsernameFromToken(tokens.get(i));
                writer.write(userId + "," + username + "," + tokens.get(i) + "\n");
            }
            System.out.println("\n✅ Token生成完成！共生成 " + tokens.size() + " 个Token");
            System.out.println("📁 CSV文件已保存: " + csvFilePath);
            System.out.println("🔑 所有用户的统一密码: " + password);
            System.out.println("\n📖 JMeter使用指南:");
            System.out.println("   1. 在JMeter中添加 'CSV Data Set Config' 元件");
            System.out.println("   2. 设置 Filename: " + csvFilePath);
            System.out.println("   3. 设置 Variable Names: userId,username,token");
            System.out.println("   4. 在HTTP请求中使用 ${token} 变量");
        } catch (IOException e) {
            System.err.println("写入文件失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 批量删除测试用户（清理数据用）
     */
    @Test
    void cleanTestUsers() {
        System.out.println("开始清理测试用户...");
        
        // 删除用户名以 test_user_ 开头的用户
        List<User> testUsers = userMapper.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User>()
                .likeRight(User::getUsername, "test_user_")
        );
        
        System.out.println("找到 " + testUsers.size() + " 个测试用户");
        
        for (User user : testUsers) {
            try {
                // 删除用户信息
                userProfileMapper.delete(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserProfile>()
                        .eq(UserProfile::getUserId, user.getId())
                );
                
                // 删除用户
                userMapper.deleteById(user.getId());
                
                // 删除Redis中的token
                String redisKey = "user:token:" + user.getId();
                redisTemplate.delete(redisKey);
                
                System.out.println("已删除: " + user.getUsername());
            } catch (Exception e) {
                System.err.println("删除用户 " + user.getUsername() + " 时出错: " + e.getMessage());
            }
        }
        
        System.out.println("✅ 测试用户清理完成！");
    }

}

