package zhang.music.controller.user;

import cn.hutool.core.util.RandomUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.dto.UserAuthDTO;
import zhang.music.pojo.po.User;

import zhang.music.pojo.vo.Result;
import zhang.music.service.UserService;
import zhang.music.util.JwtUtil;

import java.util.concurrent.TimeUnit;

/**
 * 用户认证控制器（用户端）
 */
@Tag(name = "用户管理")
@RestController("userUserController")
@RequestMapping("/user/user")
public class UserController {

    @Autowired
    private UserService userService;
    
    @Autowired
    private RedisTemplate redisTemplate;
    
    @Autowired
    private JavaMailSender mailSender;
    
    /**
     * 用户注册
     * POST /user/auth/register
     */
    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public Result<String> register(@RequestBody UserAuthDTO dto) {
        userService.register(dto);
        return Result.success("注册成功");
    }
    
    /**
     * 用户名密码登录
     * POST /user/auth/login
     */
    @Operation(summary = "用户名密码登录")
    @PostMapping("/login")
    public Result<String> login(@RequestBody UserAuthDTO dto) {
        User user = userService.loginByUsername(dto.getUsername(), dto.getPassword());
        
        // 生成 Token（包含角色信息）
        String token = JwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        
        // 存储到 Redis（1 小时过期）
        String redisKey = "user:token:" + user.getId();
        redisTemplate.opsForValue().set(redisKey, token, 1, TimeUnit.HOURS);
        
        return Result.success(token);
    }
    
    /**
     * 发送邮箱验证码
     * POST /user/auth/send-code
     */
    @Operation(summary = "发送邮箱验证码")
    @PostMapping("/send-code")
    public Result<String> sendCode(@RequestParam String email) {
        // 验证邮箱是否绑定
        userService.verifyEmailBound(email);
        
        // 生成 6 位随机验证码
        String code = RandomUtil.randomNumbers(6);
        
        // 存储到 Redis（5 分钟过期）
        String redisKey = "user:code:" + email;
        redisTemplate.opsForValue().set(redisKey, code, 5, TimeUnit.MINUTES);
        
        // 发送邮件
        sendEmail(email, code);
        
        return Result.success("验证码已发送");
    }
    
    /**
     * 发送邮件
     */
    private void sendEmail(String email, String code) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setFrom("3261895855@qq.com");
            helper.setTo(email);
            helper.setSubject("音乐系统验证码");
            helper.setText("您的验证码是：<h1 style='color: #1E90FF; font-size: 24px;'>" + code + "</h1><br>" +
                          "验证码 5 分钟内有效，请勿泄露给他人。", true);
            mailSender.send(message);
            System.out.println("邮件发送成功：" + email);
        } catch (MessagingException e) {
            e.printStackTrace();
            throw new RuntimeException("邮件发送失败：" + e.getMessage());
        }
    }
    
    /**
     * 邮箱验证码登录
     * POST /user/auth/login-by-code
     */
    @Operation(summary = "邮箱验证码登录")
    @PostMapping("/login-by-code")
    public Result<String> loginByCode(@RequestParam String email, @RequestParam String code) {
        // 验证验证码
        String redisKey = "user:code:" + email;
        String redisCode = (String) redisTemplate.opsForValue().get(redisKey);
        
        if (redisCode == null || !redisCode.equals(code)) {
            return Result.error("验证码错误或已过期");
        }
        
        // 登录
        User user = userService.loginByEmail(email);
        
        // 生成 Token（包含角色信息）
        String token = JwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        
        // 存储到 Redis
        redisTemplate.opsForValue().set("user:token:" + user.getId(), token, 1, TimeUnit.HOURS);
        
        // 删除验证码
        redisTemplate.delete(redisKey);
        
        return Result.success(token);
    }
    
    /**
     * 绑定邮箱
     * POST /user/auth/bind-email
     */
    @Operation(summary = "绑定邮箱")
    @PostMapping("/bind-email")
    public Result<String> bindEmail(@RequestParam Integer userId, @RequestParam String email) {
        userService.bindEmail(userId, email);
        return Result.success("邮箱绑定成功");
    }
    
    /**
     * 验证邮箱验证码（找回密码第一步）
     * POST /user/auth/verify-code
     */
    @Operation(summary = "验证邮箱验证码")
    @PostMapping("/verify-code")
    public Result<String> verifyCode(@RequestParam String email, @RequestParam String code) {
        // 验证验证码
        String redisKey = "user:code:" + email;
        String redisCode = (String) redisTemplate.opsForValue().get(redisKey);
        
        if (redisCode == null || !redisCode.equals(code)) {
            return Result.error("验证码错误或已过期");
        }
        
        // 生成临时 token（5 分钟有效），用于标识已通过验证
        String tempToken = java.util.UUID.randomUUID().toString().replace("-", "");
        String tokenKey = "user:reset:" + email;
        redisTemplate.opsForValue().set(tokenKey, tempToken, 5, TimeUnit.MINUTES);
        
        return Result.success(tempToken);
    }
    
    /**
     * 重置密码（需要临时 token）
     * POST /user/auth/reset-password
     */
    @Operation(summary = "重置密码")
    @PostMapping("/reset-password")
    public Result<String> resetPassword(@RequestParam String email, @RequestParam String token, @RequestParam String newPassword) {
        // 验证临时 token
        String tokenKey = "user:reset:" + email;
        String redisToken = (String) redisTemplate.opsForValue().get(tokenKey);
        
        if (redisToken == null || !redisToken.equals(token)) {
            return Result.error("验证 token 无效或已过期，请重新获取验证码");
        }
        
        // 重置密码
        userService.resetPassword(email, newPassword);
        
        // 删除临时 token
        redisTemplate.delete(tokenKey);
        
        return Result.success("密码重置成功");
    }
}
