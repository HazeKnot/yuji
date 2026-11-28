package com.yuji.shop.support;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ShopPricingTest {

    private static final LocalDateTime MORNING = LocalDateTime.of(2026, 11, 28, 8, 30);

    @Test
    void 未满49元收5元配送费() {
        assertThat(ShopPricing.deliveryFee(1980)).isEqualTo(500);
        assertThat(ShopPricing.deliveryFee(4899)).isEqualTo(500);
    }

    @Test
    void 满49元免配送费() {
        assertThat(ShopPricing.deliveryFee(4900)).isZero();
        assertThat(ShopPricing.deliveryFee(12800)).isZero();
    }

    @Test
    void 空购物袋不收配送费() {
        assertThat(ShopPricing.deliveryFee(0)).isZero();
    }

    @Test
    void 优惠不会把应付金额算成负数() {
        assertThat(ShopPricing.payable(3000, 500, 5000)).isZero();
        assertThat(ShopPricing.payable(4900, 0, 0)).isEqualTo(4900);
    }

    @Test
    void 上午生成尽快送达加最近三个时段() {
        List<ShopPricing.DeliverySlot> slots = ShopPricing.slots(MORNING);

        assertThat(slots).hasSize(4);
        assertThat(slots.get(0).code()).isEqualTo("ASAP");
        assertThat(slots.get(0).label()).contains("30 分钟");
        // 09:00 的窗口离现在不足一小时，不提供；从 11:00 开始
        assertThat(slots.get(1).label()).isEqualTo("今天 11:00-13:00");
        assertThat(slots.get(2).label()).isEqualTo("今天 13:00-15:00");
        assertThat(slots.get(3).label()).isEqualTo("今天 15:00-17:00");
    }

    @Test
    void 深夜时段顺延到明天上午() {
        List<ShopPricing.DeliverySlot> slots = ShopPricing.slots(LocalDateTime.of(2026, 11, 28, 22, 10));

        assertThat(slots.get(1).label()).isEqualTo("明天 09:00-11:00");
        assertThat(slots.get(1).start()).isEqualTo(LocalDateTime.of(2026, 11, 29, 9, 0));
    }

    @Test
    void 过期的时段编码解析为空() {
        assertThat(ShopPricing.resolveSlot("SLOT_2020010109", MORNING)).isNull();
        assertThat(ShopPricing.resolveSlot("ASAP", MORNING)).isNotNull();
        assertThat(ShopPricing.resolveSlot(null, MORNING)).isNull();
    }

    @Test
    void 订单号带时间与随机尾串() {
        assertThat(ShopPricing.orderNo(LocalDateTime.of(2026, 11, 28, 12, 30, 45), "ABCD1234"))
                .isEqualTo("SH20261128123045ABCD1234");
        assertThat(ShopPricing.orderNo(MORNING)).startsWith("SH20261128083000").hasSize(24);
    }
}
