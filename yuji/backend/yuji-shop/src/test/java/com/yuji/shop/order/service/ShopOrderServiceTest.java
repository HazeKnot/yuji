package com.yuji.shop.order.service;

import com.yuji.common.BusinessException;
import com.yuji.common.ErrorCode;
import com.yuji.shop.address.entity.ShopAddress;
import com.yuji.shop.address.mapper.ShopAddressMapper;
import com.yuji.shop.cart.mapper.ShopCartItemMapper;
import com.yuji.shop.order.dto.OrderDtos;
import com.yuji.shop.order.entity.ShopOrder;
import com.yuji.shop.order.entity.ShopOrderItem;
import com.yuji.shop.order.mapper.ShopOrderItemMapper;
import com.yuji.shop.order.mapper.ShopOrderMapper;
import com.yuji.shop.product.entity.ShopProduct;
import com.yuji.shop.product.mapper.ShopProductMapper;
import com.yuji.shop.support.TableInfoInitializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 她购下单的核心不是 CRUD，而是：库存条件扣减、价格与地址快照、取消归还、状态机。
 */
@ExtendWith(MockitoExtension.class)
class ShopOrderServiceTest {

    private static final Long USER = 7L;
    private static final Long ADDRESS = 1L;
    private static final Long PRODUCT = 10L;

    @Mock
    private ShopProductMapper productMapper;
    @Mock
    private ShopOrderMapper orderMapper;
    @Mock
    private ShopOrderItemMapper orderItemMapper;
    @Mock
    private ShopCartItemMapper cartMapper;
    @Mock
    private ShopAddressMapper addressMapper;

    @InjectMocks
    private ShopOrderService service;

    @BeforeAll
    static void initTableInfo() {
        TableInfoInitializer.init(ShopOrder.class, ShopOrderItem.class,
                com.yuji.shop.cart.entity.ShopCartItem.class);
    }

    @Test
    void 下单扣库存并写入价格与地址快照() {
        when(addressMapper.selectById(ADDRESS)).thenReturn(address(ADDRESS, USER));
        when(productMapper.selectById(PRODUCT)).thenReturn(product(PRODUCT, 1990, 30));
        when(productMapper.deductStock(PRODUCT, 2)).thenReturn(1);

        AtomicReference<ShopOrder> savedOrder = new AtomicReference<>();
        List<ShopOrderItem> savedItems = new ArrayList<>();
        when(orderMapper.insert(any(ShopOrder.class))).thenAnswer(inv -> {
            ShopOrder order = inv.getArgument(0);
            order.setId(100L);
            savedOrder.set(order);
            return 1;
        });
        when(orderMapper.selectById(anyLong())).thenAnswer(inv -> savedOrder.get());
        when(orderItemMapper.insert(any(ShopOrderItem.class))).thenAnswer(inv -> {
            savedItems.add(inv.getArgument(0));
            return 1;
        });
        when(orderItemMapper.selectList(any())).thenAnswer(inv -> savedItems);
        when(cartMapper.delete(any())).thenReturn(1);

        OrderDtos.OrderVO vo = service.create(USER, new OrderDtos.CreateOrderReq(
                ADDRESS, "ASAP", "放门口谢谢",
                List.of(new OrderDtos.OrderItemReq(PRODUCT, 2))));

        assertThat(vo.status()).isEqualTo("PENDING_PAY");
        assertThat(vo.statusLabel()).isEqualTo("待支付");
        assertThat(vo.itemsAmountCents()).isEqualTo(3980);
        assertThat(vo.deliveryFeeCents()).isEqualTo(500);
        assertThat(vo.payableCents()).isEqualTo(4480);
        assertThat(vo.deliverySlot()).contains("30 分钟");
        assertThat(vo.receiver()).isEqualTo("小满");
        assertThat(vo.addressText()).isEqualTo("杭州市西湖区文三路 100 号");
        assertThat(vo.items()).hasSize(1);
        assertThat(vo.items().get(0).name()).isEqualTo("有机棉日用卫生巾 10 片");
        assertThat(vo.items().get(0).subtotalCents()).isEqualTo(3980);
        assertThat(vo.itemCount()).isEqualTo(2);

        verify(productMapper).deductStock(PRODUCT, 2);
        verify(cartMapper).delete(any());
    }

    @Test
    void 满49元免配送费() {
        when(addressMapper.selectById(ADDRESS)).thenReturn(address(ADDRESS, USER));
        when(productMapper.selectById(PRODUCT)).thenReturn(product(PRODUCT, 2500, 30));
        when(productMapper.deductStock(PRODUCT, 2)).thenReturn(1);
        AtomicReference<ShopOrder> savedOrder = new AtomicReference<>();
        List<ShopOrderItem> savedItems = new ArrayList<>();
        when(orderMapper.insert(any(ShopOrder.class))).thenAnswer(inv -> {
            ShopOrder order = inv.getArgument(0);
            order.setId(101L);
            savedOrder.set(order);
            return 1;
        });
        when(orderMapper.selectById(anyLong())).thenAnswer(inv -> savedOrder.get());
        when(orderItemMapper.insert(any(ShopOrderItem.class))).thenAnswer(inv -> {
            savedItems.add(inv.getArgument(0));
            return 1;
        });
        when(orderItemMapper.selectList(any())).thenAnswer(inv -> savedItems);
        when(cartMapper.delete(any())).thenReturn(1);

        OrderDtos.OrderVO vo = service.create(USER, new OrderDtos.CreateOrderReq(
                ADDRESS, "ASAP", null, List.of(new OrderDtos.OrderItemReq(PRODUCT, 2))));

        assertThat(vo.deliveryFeeCents()).isZero();
        assertThat(vo.payableCents()).isEqualTo(5000);
    }

    @Test
    void 并发下抢不到库存则整单失败且不写订单() {
        when(addressMapper.selectById(ADDRESS)).thenReturn(address(ADDRESS, USER));
        when(productMapper.selectById(PRODUCT)).thenReturn(product(PRODUCT, 1990, 1));
        when(productMapper.deductStock(PRODUCT, 2)).thenReturn(0);

        assertThatThrownBy(() -> service.create(USER, new OrderDtos.CreateOrderReq(
                ADDRESS, "ASAP", null, List.of(new OrderDtos.OrderItemReq(PRODUCT, 2)))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("库存不足")
                .extracting("code").isEqualTo(ErrorCode.CONFLICT.getCode());

        verify(orderMapper, never()).insert(any(ShopOrder.class));
    }

    @Test
    void 空商品清单不能下单() {
        assertThatThrownBy(() -> service.create(USER, new OrderDtos.CreateOrderReq(
                ADDRESS, "ASAP", null, List.of())))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(ErrorCode.PARAM_ERROR.getCode());
    }

    @Test
    void 不能使用别人的收货地址() {
        when(addressMapper.selectById(ADDRESS)).thenReturn(address(ADDRESS, 99L));

        assertThatThrownBy(() -> service.create(USER, new OrderDtos.CreateOrderReq(
                ADDRESS, "ASAP", null, List.of(new OrderDtos.OrderItemReq(PRODUCT, 1)))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("收货地址不存在");
    }

    @Test
    void 取消订单归还库存且状态只取消一次() {
        ShopOrder order = order(5L, USER, "PAID");
        when(orderMapper.selectById(5L)).thenReturn(order);
        when(orderItemMapper.selectList(any())).thenReturn(List.of(item(5L, PRODUCT, 2)));
        when(productMapper.restoreStock(PRODUCT, 2)).thenReturn(1);

        OrderDtos.OrderVO vo = service.cancel(USER, 5L);

        assertThat(vo.status()).isEqualTo("CANCELLED");
        assertThat(vo.cancelledAt()).isNotNull();
        verify(productMapper).restoreStock(PRODUCT, 2);
        verify(orderMapper).updateById(order);
    }

    @Test
    void 已完成的订单不能取消() {
        when(orderMapper.selectById(5L)).thenReturn(order(5L, USER, "COMPLETED"));

        assertThatThrownBy(() -> service.cancel(USER, 5L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不能取消");

        verify(productMapper, never()).restoreStock(anyLong(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void 配送中的订单不能再支付() {
        when(orderMapper.selectById(5L)).thenReturn(order(5L, USER, "DELIVERING"));

        assertThatThrownBy(() -> service.pay(USER, 5L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不能支付");
    }

    @Test
    void 运营按状态机推进订单() {
        ShopOrder order = order(5L, USER, "PAID");
        when(orderMapper.selectById(5L)).thenReturn(order);
        when(orderItemMapper.selectList(any())).thenReturn(List.of());

        OrderDtos.OrderVO vo = service.updateStatusByOps(5L, "PICKING");

        assertThat(vo.status()).isEqualTo("PICKING");
        assertThat(vo.statusLabel()).isEqualTo("拣货中");
        verify(orderMapper).updateById(order);
    }

    @Test
    void 运营不能跳过拣货直接完成() {
        when(orderMapper.selectById(5L)).thenReturn(order(5L, USER, "PAID"));

        assertThatThrownBy(() -> service.updateStatusByOps(5L, "COMPLETED"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不能从");
    }

    private static ShopAddress address(Long id, Long userId) {
        ShopAddress address = new ShopAddress();
        address.setId(id);
        address.setUserId(userId);
        address.setReceiver("小满");
        address.setPhone("13800000001");
        address.setCity("杭州市");
        address.setDistrict("西湖区");
        address.setDetail("文三路 100 号");
        return address;
    }

    private static ShopProduct product(Long id, int priceCents, int stock) {
        ShopProduct product = new ShopProduct();
        product.setId(id);
        product.setName("有机棉日用卫生巾 10 片");
        product.setSpec("245mm×10片");
        product.setUnit("盒");
        product.setPriceCents(priceCents);
        product.setStock(stock);
        product.setIcon("🌿");
        product.setTone("mint");
        product.setStatus("ACTIVE");
        return product;
    }

    private static ShopOrder order(Long id, Long userId, String status) {
        ShopOrder order = new ShopOrder();
        order.setId(id);
        order.setUserId(userId);
        order.setStatus(status);
        order.setOrderNo("SH20261128120000ABCD1234");
        order.setReceiver("小满");
        order.setPhone("13800000001");
        order.setAddressText("杭州市西湖区文三路 100 号");
        order.setDeliverySlot("尽快送达（约 30 分钟）");
        order.setItemsAmountCents(3980);
        order.setDeliveryFeeCents(500);
        order.setDiscountCents(0);
        order.setPayableCents(4480);
        return order;
    }

    private static ShopOrderItem item(Long orderId, Long productId, int quantity) {
        ShopOrderItem item = new ShopOrderItem();
        item.setOrderId(orderId);
        item.setProductId(productId);
        item.setProductName("有机棉日用卫生巾 10 片");
        item.setPriceCents(1990);
        item.setQuantity(quantity);
        item.setSubtotalCents(1990 * quantity);
        return item;
    }
}
