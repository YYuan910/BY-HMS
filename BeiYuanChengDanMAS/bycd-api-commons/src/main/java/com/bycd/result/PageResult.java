package com.bycd.result;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 统一分页结果。
 */
@Data
public class PageResult<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前页数据
     */
    private List<T> records = Collections.emptyList();

    /**
     * 总记录数
     */
    private long total;

    /**
     * 当前页码，从 1 开始
     */
    private long current;

    /**
     * 每页条数
     */
    private long size;

    /**
     * 总页数
     */
    private long pages;

    public static <T> PageResult<T> of(List<T> records, long total, long current, long size) {
        PageResult<T> pageResult = new PageResult<>();
        pageResult.setRecords(records == null ? Collections.emptyList() : records);
        pageResult.setTotal(total);
        pageResult.setCurrent(current);
        pageResult.setSize(size);
        pageResult.setPages(size <= 0 ? 0 : (total + size - 1) / size);
        return pageResult;
    }

    public static <T> PageResult<T> empty(long current, long size) {
        return of(Collections.emptyList(), 0L, current, size);
    }
}
