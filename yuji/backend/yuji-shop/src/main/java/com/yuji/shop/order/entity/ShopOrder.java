package com.yuji.shop.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("shop_order")
public class ShopOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long userId;

    /** PENDING_PAY / PAID / PICKING / DELIVERING / COMPLETED / CANCELLED */
    private String status;

    private String receiver;

    private String phone;

    private String addressText;

    private String deliverySlot;

    private String remark;

    private Integer itemsAmountCents;

    private Integer deliveryFeeCents;

    private Integer discountCents;

    private Integer payableCents;

    private String payMethod;

    private LocalDateTime paidAt;

    private LocalDateTime deliveredAt;

    private LocalDateTime cancelledAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
