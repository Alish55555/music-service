package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import zhang.music.pojo.po.UserProfile;

/**
 * 用户信息 Mapper 接口
 */
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {
    
}
