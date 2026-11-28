package com.yuji.shop.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("shop_order_item")
public class ShopOrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long productId;

    private String productName;

    private String spec;

    private String unit;

    private String icon;

    private String tone;

    private Integer priceCents;

    private Integer quantity;

    private Integer subtotalCents;
}
