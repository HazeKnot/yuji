package com.yuji.shop.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yuji.shop.product.entity.ShopProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ShopProductMapper extends BaseMapper<ShopProduct> {

    /**
     * 条件扣减库存：只有库存足够时才会更新成功。
     * 并发下单时由数据库行锁保证不会超卖（返回 0 即视为库存不足）。
     */
    @Update("""
            UPDATE shop_product
               SET stock = stock - #{quantity},
                   sold_count = sold_count + #{quantity},
                   updated_at = NOW()
             WHERE id = #{productId}
               AND stock >= #{quantity}
               AND deleted_at IS NULL
            """)
    int deductStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    /** 取消订单时归还库存与销量 */
    @Update("""
            UPDATE shop_product
               SET stock = stock + #{quantity},
                   sold_count = GREATEST(sold_count - #{quantity}, 0),
                   updated_at = NOW()
             WHERE id = #{productId}
            """)
    int restoreStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
