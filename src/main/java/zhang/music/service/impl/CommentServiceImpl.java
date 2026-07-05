package zhang.music.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import zhang.music.context.BaseContext;
import zhang.music.mapper.CommentLikeMapper;
import zhang.music.mapper.CommentMapper;
import zhang.music.mapper.SongMapper;
import zhang.music.mapper.UserProfileMapper;
import zhang.music.pojo.dto.CommentDTO;
import zhang.music.pojo.po.Comment;
import zhang.music.pojo.po.CommentLike;
import zhang.music.pojo.po.Song;
import zhang.music.pojo.po.UserProfile;
import zhang.music.pojo.vo.CommentVO;
import zhang.music.pojo.vo.QueryPageVO;
import zhang.music.service.CommentService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 评论服务实现类（用户端）
 */
@SuppressWarnings("ALL")
@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    @Autowired
    private UserProfileMapper userProfileMapper;
    
    @Autowired
    private SongMapper songMapper;
    
    @Autowired
    private CommentLikeMapper commentLikeMapper;

    /**
     * 分页查询评论列表（按点赞量降序）
     * @param songId 歌曲ID
     * @param current 当前页码
     * @param size 每页大小
     * @param parentId 父评论ID（为空时查询楼主评论，不为空时查询子评论）
     * @return 分页结果
     */
    @Override
    public QueryPageVO<CommentVO> pageQueryBySongId(Integer songId, Integer current, Integer size, Integer parentId) {
        // 创建 MyBatis-Plus 的 Page 对象
        Page<Comment> mpPage = new Page<>(current, size);
        
        // 构建查询条件
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getSongId, songId);
        
        // 根据 parentId 过滤
        if (parentId != null) {
            // 查询指定评论下的子评论
            wrapper.eq(Comment::getParentId, parentId);
        } else {
            // 查询楼主评论（一级评论）
            wrapper.eq(Comment::getParentId, 0);
        }
        
        // 按点赞量降序排序
        wrapper.orderByDesc(Comment::getLikeCount);
        
        // 执行分页查询
        Page<Comment> result = baseMapper.selectPage(mpPage, wrapper);
        
        // 转换为 QueryPageVO
        QueryPageVO<CommentVO> pageVO = new QueryPageVO<>();
        pageVO.setTotal(result.getTotal());
        
        List<CommentVO> records = new ArrayList<>();
        for (Comment comment : result.getRecords()) {
            // 使用 BeanUtil 拷贝基础属性
            CommentVO commentVO = BeanUtil.copyProperties(comment, CommentVO.class);
            
            // 查询评论人信息
            UserProfile userProfile = userProfileMapper.selectById(comment.getUserId());
            if (userProfile != null) {
                commentVO.setAvatar(userProfile.getAvatar());
                commentVO.setNickname(userProfile.getNickname());
            }
            
            // 如果是二级评论，查询被回复用户的昵称
            if (comment.getReplyToUserId() != null) {
                // 查询父评论（一级评论）
                Comment parentComment = this.getById(comment.getParentId());
                
                // 如果被回复用户不是父评论的用户（即不是楼主），才显示被回复用户昵称
                if (parentComment != null && !comment.getReplyToUserId().equals(parentComment.getUserId())) {
                    UserProfile replyToUser = userProfileMapper.selectById(comment.getReplyToUserId());
                    if (replyToUser != null) {
                        commentVO.setReplyToNickname(replyToUser.getNickname());
                    }
                }
            }
            
            records.add(commentVO);
        }
        pageVO.setRecords(records);
        
        return pageVO;
    }

    /**
     * 发布评论
     * @param dto 评论信息
     */
    @Override
    public void addComment(CommentDTO dto) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 验证评论内容
        if (dto.getContent() == null || dto.getContent().trim().isEmpty()) {
            throw new RuntimeException("评论内容不能为空");
        }
        
        // 验证歌曲是否存在
        Song song = songMapper.selectById(dto.getSongId());
        if (song == null) {
            throw new RuntimeException("歌曲不存在");
        }
        
        // 如果是回复评论，验证父评论是否存在
        if (dto.getParentId() != null && dto.getParentId() != 0) {
            Comment parentComment = this.getById(dto.getParentId());
            if (parentComment == null) {
                throw new RuntimeException("父评论不存在");
            }
        }
        
        // 创建评论对象
        Comment comment = new Comment();
        BeanUtil.copyProperties(dto, comment);
        comment.setUserId(userId);
        comment.setLikeCount(0); // 初始点赞数为0
        
        // 如果没有设置 parentId，默认为 0（顶级评论）
        if (comment.getParentId() == null) {
            comment.setParentId(0);
        }
        
        comment.setCreateTime(LocalDateTime.now());
        
        // 保存评论
        this.save(comment);
    }
    
    /**
     * 判断评论是否为当前用户的评论
     * @param commentId 评论ID
     * @return true-是当前用户的评论，false-不是
     */
    @Override
    public boolean isCurrentUserComment(Integer commentId) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            return false;
        }
        
        // 查询评论
        Comment comment = this.getById(commentId);
        if (comment == null) {
            return false;
        }
        
        // 判断是否为当前用户的评论
        return userId.equals(comment.getUserId());
    }
    
    /**
     * 删除评论（只能删除自己的评论）
     * - 如果是楼主评论（parentId=0），删除该评论及其所有子评论
     * - 如果不是楼主评论，删除该评论及所有回复它的评论
     * - 同时删除这些评论的所有点赞记录
     * @param commentId 评论ID
     */
    @Override
    public void deleteComment(Integer commentId) {
        // 获取当前用户ID
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        
        // 查询评论是否存在
        Comment comment = this.getById(commentId);
        if (comment == null) {
            throw new RuntimeException("评论不存在");
        }
        
        // 验证是否为当前用户的评论
        if (!userId.equals(comment.getUserId())) {
            throw new RuntimeException("只能删除自己的评论");
        }
        
        // 构建查询条件：查询该评论及其所有子评论/回复的 ID
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Comment::getId, commentId)
                    .or()
                    .eq(Comment::getParentId, commentId)
                    .or()
                    .eq(Comment::getReplyToUserId, commentId);
        List<Comment> commentsToDelete = this.list(queryWrapper);
        
        // 提取所有要删除的评论 ID
        List<Integer> commentIds = commentsToDelete.stream()
                .map(Comment::getId)
                .collect(java.util.stream.Collectors.toList());
        
        // 删除这些评论的所有点赞记录
        if (!commentIds.isEmpty()) {
            LambdaQueryWrapper<CommentLike> likeWrapper = new LambdaQueryWrapper<>();
            likeWrapper.in(CommentLike::getCommentId, commentIds);
            commentLikeMapper.delete(likeWrapper);
        }
        
        // 删除评论
        this.removeByIds(commentIds);
    }
}
