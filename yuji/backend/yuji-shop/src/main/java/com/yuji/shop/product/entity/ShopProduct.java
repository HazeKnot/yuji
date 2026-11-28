package com.yuji.shop.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("shop_product")
public class ShopProduct {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long categoryId;

    private String name;

    private String subtitle;

    private String brand;

    private String spec;

    private String unit;

    /** 现价（分） */
    private Integer priceCents;

    /** 划线价（分） */
    private Integer originalPriceCents;

    private Integer stock;

    private Integer soldCount;

    /** emoji 图标（演示环境不依赖图片资源） */
    private String icon;

    /** mint / pink / amber / blue / sand */
    private String tone;

    /** 逗号分隔 */
    private String tags;

    private String description;

    /** ACTIVE / OFF_SHELF */
    private String status;

    private Integer sortNo;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime deletedAt;
}
