package com.yuji.shop.support;

import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/** 统一分页返回：records / total / page / size / hasMore */
public record PageVO<T>(List<T> records, long total, int page, int size, boolean hasMore) {

    public static <T> PageVO<T> of(IPage<?> page, List<T> records) {
        return new PageVO<>(records, page.getTotal(), (int) page.getCurrent(), (int) page.getSize(),
                page.getCurrent() * page.getSize() < page.getTotal());
    }

    public static <T> PageVO<T> single(List<T> records) {
        return new PageVO<>(records, records.size(), 1, Math.max(1, records.size()), false);
    }
}
