package com.yuji.shop.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record OrderItemReq(
            @NotNull Long productId,
            @NotNull @Min(1) @Max(99) Integer quantity
    ) {
    }

    public record CreateOrderReq(
            @NotNull Long addressId,
            @NotBlank @Size(max = 40) String slotCode,
            @Size(max = 200) String remark,
            @NotEmpty @Valid List<OrderItemReq> items
    ) {
    }

    public record OrderItemVO(
            Long productId,
            String name,
            String spec,
            String unit,
            String icon,
            String tone,
            Integer priceCents,
            Integer quantity,
            Integer subtotalCents
    ) {
    }

    public record OrderVO(
            Long id,
            String orderNo,
            String status,
            String statusLabel,
            String receiver,
            String phone,
            String addressText,
            String deliverySlot,
            String remark,
            Integer itemsAmountCents,
            Integer deliveryFeeCents,
            Integer discountCents,
            Integer payableCents,
            Integer itemCount,
            String preview,
            LocalDateTime createdAt,
            LocalDateTime paidAt,
            LocalDateTime deliveredAt,
            LocalDateTime cancelledAt,
            List<OrderItemVO> items
    ) {
    }
}
