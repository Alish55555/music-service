package zhang.music.controller.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import zhang.music.pojo.dto.UserProfileDTO;
import zhang.music.pojo.vo.Result;
import zhang.music.pojo.vo.UserProfileVO;
import zhang.music.service.UserProfileService;

/**
 * 用户信息管理控制器（用户端）
 */
@Tag(name = "用户信息管理")
@RestController("userProfileController")
@RequestMapping("/user/profile")
public class UserProfileController {

    @Autowired
    private UserProfileService userProfileService;

    /**
     * 查询当前用户信息
     * GET /user/profile/current
     */
    @Operation(summary = "查询当前用户信息")
    @GetMapping("/current")
    public Result<UserProfileVO> getCurrentUserProfile() {
        UserProfileVO profile = userProfileService.getCurrentUserProfile();
        return Result.success(profile);
    }

    /**
     * 根据用户ID查询用户信息
     * GET /user/profile/{userId}
     */
    @Operation(summary = "根据用户ID查询用户信息")
    @GetMapping("/{userId}")
    public Result<UserProfileVO> getUserProfileById(@PathVariable Integer userId) {
        UserProfileVO profile = userProfileService.getUserProfileById(userId);
        return Result.success(profile);
    }

    /**
     * 修改当前用户信息
     * PUT /user/profile/current
     */
    @Operation(summary = "修改当前用户信息")
    @PutMapping("/current")
    public Result<Void> updateCurrentUserProfile(@RequestBody UserProfileDTO dto) {
        userProfileService.updateCurrentUserProfile(dto);
        return Result.success();
    }
}
