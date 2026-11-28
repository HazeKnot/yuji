package com.yuji.shop.admin.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ShopAdminDtos {

    private ShopAdminDtos() {
    }

    public record ProductReq(
            @NotBlank @Size(max = 80) String name,
            @NotNull Long categoryId,
            @Size(max = 120) String subtitle,
            @Size(max = 40) String brand,
            @Size(max = 60) String spec,
            @Size(max = 20) String unit,
            @NotNull @Min(1) Integer priceCents,
            Integer originalPriceCents,
            @NotNull @Min(0) Integer stock,
            @Size(max = 16) String icon,
            String tone,
            @Size(max = 120) String tags,
            @Size(max = 600) String description,
            String status,
            Integer sortNo
    ) {
    }

    public record OrderStatusReq(
            @NotBlank String status
    ) {
    }

    public record ShopOverviewVO(
            long todayOrders,
            long todayRevenueCents,
            long pendingOrders,
            long lowStockProducts,
            long activeProducts,
            long totalOrders
    ) {
    }
}
