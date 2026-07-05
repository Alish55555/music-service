package zhang.music.pojo.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 评论点赞表
 */
@Data
@TableName("comment_like")
public class CommentLike {
    /**
     * 主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;
    
    /**
     * 评论ID
     */
    private Integer commentId;
    
    /**
     * 点赞用户ID
     */
    private Integer userId;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
