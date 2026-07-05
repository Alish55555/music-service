package zhang.music.pojo.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 评论 VO 类
 */
@Data
public class CommentVO {
    
    /**
     * 评论ID
     */
    private Integer id;
    
    /**
     * 歌曲ID
     */
    private Integer songId;
    
    /**
     * 评论人ID
     */
    private Integer userId;
    
    /**
     * 评论人头像
     */
    private String avatar;
    
    /**
     * 评论人昵称
     */
    private String nickname;
    
    /**
     * 被回复的用户昵称（仅二级评论有值）
     */
    private String replyToNickname;
    
    /**
     * 评论内容
     */
    private String content;
    
    /**
     * 点赞量
     */
    private Integer likeCount;
    
    /**
     * 评论时间
     */
    private LocalDateTime createTime;
}
