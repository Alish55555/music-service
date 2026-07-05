package zhang.music.pojo.dto;

import lombok.Data;

/**
 * 评论 DTO 类
 */
@Data
public class CommentDTO {
    
    /**
     * 歌曲ID
     */
    private Integer songId;
    
    /**
     * 评论内容
     */
    private String content;
    
    /**
     * 父评论ID（0=顶级评论，非0=回复某条评论）
     */
    private Integer parentId;
    
    /**
     * 被回复的用户ID（仅二级评论有值）
     */
    private Integer replyToUserId;
}
