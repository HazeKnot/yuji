package com.yuji.shop.product.dto;

import java.util.List;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record CategoryVO(Long id, String name, String icon) {
    }

    /**
     * 列表与详情共用一个 VO（详情多 description），避免前端维护两套字段。
     */
    public record ProductVO(
            Long id,
            Long categoryId,
            String categoryName,
            String name,
            String subtitle,
            String brand,
            String spec,
            String unit,
            Integer priceCents,
            Integer originalPriceCents,
            Integer stock,
            Integer soldCount,
            String icon,
            String tone,
            List<String> tags,
            String description,
            String status,
            Integer sortNo
    ) {
    }

    /** 配送时段只暴露 code 与文案，具体起止时间不下发 */
    public record SlotVO(String code, String label) {
    }
}
