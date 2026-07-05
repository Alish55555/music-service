package zhang.music.pojo.po;

import lombok.Data;

/**
 * 通用查询实体类
 */
@Data
public class QueryPage {
    /**
     * 页码
     */
    private Integer current;
    /**
     * 每页条数
     */
    private Integer size;
    /**
     * 搜索名称
     */
    private String keyword;
    /**
     * 状态筛选
     */
    private Integer status;



    /**
     * 是否推荐：0-否，1-是
     */
    private Integer isRecommend;



    /**
     * 艺术家/歌手名称
     */
    private String artistName;
    /**
     * 地区 ID（外键关联 region 表）
     */
    private Integer regionId;
    /**
     * 类型：1-男 2-女 3-组合
     */
    private Integer type;




    /**
     * 分类 ID（外键关联 category 表）
     */
    private Integer categoryId;
    /**
     * 分类类型：1-歌曲分类 2-歌单分类
     */
    private Byte categoryType;


    

}
