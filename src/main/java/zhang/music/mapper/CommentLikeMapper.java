package zhang.music.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import zhang.music.pojo.po.CommentLike;

import java.util.List;

/**
 * 评论点赞 Mapper 接口
 */
@Mapper
public interface CommentLikeMapper extends BaseMapper<CommentLike> {
    
    /**
     * 批量插入点赞记录（忽略重复）
     * @param likeList 点赞记录列表
     * @return 插入数量
     */
    @Insert("<script>" +
            "INSERT IGNORE INTO comment_like (comment_id, user_id, create_time) VALUES " +
            "<foreach collection='list' item='item' separator=','>" +
            "(#{item.commentId}, #{item.userId}, NOW())" +
            "</foreach>" +
            "</script>")
    int batchInsertIgnore(@Param("list") List<CommentLike> likeList);
    
    /**
     * 批量删除点赞记录
     * @param commentId 评论ID
     * @param userIds 用户ID列表
     * @return 删除数量
     */
    @Delete("<script>" +
            "DELETE FROM comment_like WHERE comment_id = #{commentId} AND user_id IN " +
            "<foreach collection='userIds' item='userId' open='(' separator=',' close=')'>" +
            "#{userId}" +
            "</foreach>" +
            "</script>")
    int batchDeleteByCommentAndUsers(@Param("commentId") Integer commentId, @Param("userIds") List<Integer> userIds);
}
