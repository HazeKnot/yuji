package com.yuji.shop.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("shop_category")
public class ShopCategory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String icon;

    private Integer sortNo;

    /** ACTIVE / HIDDEN */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
