package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import zhang.music.pojo.po.PlayRecord;

/**
 * 播放记录 Mapper 接口
 */
@Mapper
public interface PlayRecordMapper extends BaseMapper<PlayRecord> {
    
}
