package com.eldercare.common.result;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用分页查询参数，page 从 1 开始。
 */
@Data
public class PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final long DEFAULT_PAGE = 1L;
    private static final long DEFAULT_SIZE = 10L;
    private static final long MAX_SIZE = 100L;

    /** 页码，默认 1 */
    private long page = DEFAULT_PAGE;

    /** 每页条数，默认 10，最大 100 */
    private long size = DEFAULT_SIZE;

    public long getPage() {
        return page < 1 ? DEFAULT_PAGE : page;
    }

    public long getSize() {
        if (size < 1) {
            return DEFAULT_SIZE;
        }
        return size > MAX_SIZE ? MAX_SIZE : size;
    }
}
