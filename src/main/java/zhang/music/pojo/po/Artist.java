package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 歌手表
 */
@Data
@TableName("artist")
public class Artist {
    
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 歌手名
     */
    private String name;
    
    /**
     * 头像 URL
     */
    private String avatar;
    
    /**
     * 地区 ID（外键关联 region 表）
     */
    private Integer regionId;
    
    /**
     * 类型：1-男 2-女 3-组合
     */
    private Integer type;
    
    /**
     * 简介
     */
    private String description;
    
    /**
     * 歌曲数量（冗余字段）
     */
    private Integer songCount;
    
    /**
     * 状态：0-禁用 1-正常
     */
    private Integer status;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
