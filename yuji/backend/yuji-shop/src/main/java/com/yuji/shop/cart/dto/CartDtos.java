package com.yuji.shop.cart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public final class CartDtos {

    private CartDtos() {
    }

    public record AddCartReq(
            @NotNull Long productId,
            @NotNull @Min(1) @Max(99) Integer quantity
    ) {
    }

    public record UpdateCartReq(
            @NotNull @Min(1) @Max(99) Integer quantity
    ) {
    }

    public record CartItemVO(
            Long id,
            Long productId,
            String name,
            String spec,
            String unit,
            Integer priceCents,
            String icon,
            String tone,
            Integer quantity,
            Integer subtotalCents,
            Integer stock
    ) {
    }

    public record CartVO(
            List<CartItemVO> items,
            int totalQuantity,
            int itemsAmountCents,
            int deliveryFeeCents,
            int payableCents,
            int freeDeliveryThresholdCents
    ) {
    }
}
