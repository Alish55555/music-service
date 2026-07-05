package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 评论表
 */
@Data
@TableName("comment")
public class Comment {
    /**
     * 主键 ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 用户 ID（外键关联 user 表）
     */
    private Integer userId;
    
    /**
     * 歌曲 ID（外键关联 song 表）
     */
    private Integer songId;
    
    /**
     * 评论内容
     */
    private String content;
    
    /**
     * 点赞数
     */
    private Integer likeCount;
    
    /**
     * 父评论ID（0=顶级评论，非0=所属的楼主评论ID）
     */
    private Integer parentId;
    
    /**
     * 被回复的用户ID（仅二级评论有值，用于显示"回复 @某人"）
     */
    private Integer replyToUserId;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
