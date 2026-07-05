package zhang.music.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import zhang.music.pojo.dto.UserAuthDTO;
import zhang.music.pojo.po.QueryPage;
import zhang.music.pojo.po.User;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.pojo.vo.Result;
import zhang.music.pojo.vo.UserVO;
import zhang.music.service.UserService;
import zhang.music.util.JwtUtil;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 用户管理控制器（后台管理）
 */
@Tag(name = "用户管理")
@RestController("adminUserController")
@RequestMapping("/admin/user")
public class UserController {

    @Autowired
    private UserService userService;
    
    @Autowired
    private RedisTemplate redisTemplate;

    /**
     * 1️⃣ 用户列表（分页 + 搜索）
     * GET /admin/user/list
     */
    @Operation(summary = "用户列表")
    @GetMapping("/page")
    public Result<QueryPageVO<UserVO>> PageQuery(QueryPage queryPage) {
        QueryPageVO<UserVO> pageVO = userService.getUserList(queryPage);
        return Result.success(pageVO);
    }

    /**
     * 2️⃣ 设置用户状态（封禁/解封）- 批量操作
     * POST /admin/user/status?ids=1,2,3&status=0
     */
    @Operation(summary = "批量设置用户状态")
    @PostMapping("/status")
    public Result<Void> setUserStatus(@RequestParam List<Integer> ids, @RequestParam Integer status) {
        userService.setUserStatus(ids, status);
        return Result.success();
    }

    /**
     * 4️⃣ 删除用户 - 批量操作
     * DELETE /admin/user/delete?ids=1,2,3
     */
    @Operation(summary = "批量删除用户")
    @DeleteMapping("/delete")
    public Result<Void> deleteUser(@RequestParam List<Integer> ids) {
        userService.deleteUser(ids);
        return Result.success();
    }




    /**
     * 管理员登录
     * POST /admin/user/login
     */
    @Operation(summary = "管理员登录")
    @PostMapping("/login")
    public Result<String> login(@RequestBody UserAuthDTO dto) {
        User user = userService.loginByUsername(dto.getUsername(), dto.getPassword());
        
        // 验证是否为管理员
        if (user.getRole() == null || user.getRole() != 1) {
            return Result.error("无权登录，需要管理员权限");
        }

        // 生成 Token（包含角色信息）
        String token = JwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());

        // 存储到 Redis（1 小时过期）
        String redisKey = "admin:token:" + user.getId();
        redisTemplate.opsForValue().set(redisKey, token, 6, TimeUnit.HOURS);

        return Result.success(token);
    }
}
