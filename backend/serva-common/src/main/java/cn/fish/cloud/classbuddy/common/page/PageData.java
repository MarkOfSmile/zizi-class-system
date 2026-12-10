package cn.fish.cloud.classbuddy.common.page;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * 分页结果：跨层统一使用的分页数据载体。
 *
 * @param <T> 记录类型
 */
@Getter
@Setter
public class PageData<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 当前页记录 */
    private List<T> records = new ArrayList<>();

    /** 当前页码，从 1 开始 */
    private long pageNumber;

    /** 每页记录数 */
    private long pageSize;

    /** 总记录数 */
    private long total;

    /** 总页数 */
    private long totalPage;

    /**
     * 构造分页结果。
     *
     * @param records    当前页记录
     * @param pageNumber 当前页码
     * @param pageSize   每页记录数
     * @param total      总记录数
     * @param <T>        记录类型
     * @return 分页结果
     */
    public static <T> PageData<T> of(List<T> records, long pageNumber, long pageSize, long total) {
        PageData<T> pageData = new PageData<>();
        pageData.setRecords(records == null ? new ArrayList<>() : records);
        pageData.setPageNumber(pageNumber);
        pageData.setPageSize(pageSize);
        pageData.setTotal(total);
        pageData.setTotalPage(pageSize <= 0 ? 0 : (total + pageSize - 1) / pageSize);
        return pageData;
    }

    /**
     * 转换记录类型，保留分页元数据。
     *
     * @param mapper 记录转换函数
     * @param <R>    目标记录类型
     * @return 转换后的分页结果
     */
    public <R> PageData<R> map(Function<T, R> mapper) {
        List<R> mapped = records.stream().map(mapper).toList();
        return PageData.of(mapped, pageNumber, pageSize, total);
    }
}
