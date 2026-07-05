package zhang.music.pojo.vo;

import lombok.Data;
import java.util.List;

/**
 * 分页 VO 类
 * @param <T> 数据类型
 */
@Data
public class QueryPageVO<T> {
    /**
     * 总条数
     */
    private Long total;
    
    /**
     * 当前页数据列表
     */
    private List<T> records;
}
