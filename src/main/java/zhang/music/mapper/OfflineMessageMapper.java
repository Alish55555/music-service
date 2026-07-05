package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import zhang.music.pojo.po.OfflineMessage;

/**
 * 离线消息 Mapper
 */
@Mapper
public interface OfflineMessageMapper extends BaseMapper<OfflineMessage> {
}
