package com.aishop.common;

import java.util.List;

public record PageResult<T>(List<T> records, long total, long pageNum, long pageSize) {
    public static <T> PageResult<T> of(List<T> records, long total, long pageNum, long pageSize) {
        return new PageResult<>(records, total, pageNum, pageSize);
    }
}
