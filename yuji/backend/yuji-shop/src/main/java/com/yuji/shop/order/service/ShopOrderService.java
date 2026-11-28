package com.yuji.shop.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yuji.common.BusinessException;
import com.yuji.common.ErrorCode;
import com.yuji.shop.address.entity.ShopAddress;
import com.yuji.shop.address.mapper.ShopAddressMapper;
import com.yuji.shop.cart.entity.ShopCartItem;
import com.yuji.shop.cart.mapper.ShopCartItemMapper;
import com.yuji.shop.order.dto.OrderDtos;
import com.yuji.shop.order.entity.ShopOrder;
import com.yuji.shop.order.entity.ShopOrderItem;
import com.yuji.shop.order.mapper.ShopOrderItemMapper;
import com.yuji.shop.order.mapper.ShopOrderMapper;
import com.yuji.shop.product.dto.ProductDtos;
import com.yuji.shop.product.entity.ShopProduct;
import com.yuji.shop.product.mapper.ShopProductMapper;
import com.yuji.shop.support.OrderStatus;
import com.yuji.shop.support.PageVO;
import com.yuji.shop.support.ShopPricing;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ShopOrderService {

    private static final int MAX_LINES = 30;

    private final ShopProductMapper productMapper;
    private final ShopOrderMapper orderMapper;
    private final ShopOrderItemMapper orderItemMapper;
    private final ShopCartItemMapper cartMapper;
    private final ShopAddressMapper addressMapper;

    public List<ProductDtos.SlotVO> slots() {
        return ShopPricing.slots(LocalDateTime.now()).stream()
                .map(s -> new ProductDtos.SlotVO(s.code(), s.label()))
                .toList();
    }

    /**
     * 下单：库存条件扣减 → 商品与地址快照 → 生成订单 → 清理购物袋。
     * 全程一个事务，任何一件商品库存不足都会整体回滚，不会出现「扣了一半」。
     */
    @Transactional
    public OrderDtos.OrderVO create(Long userId, OrderDtos.CreateOrderReq req) {
        Map<Long, Integer> quantities = mergeItems(req.items());
        if (quantities.size() > MAX_LINES) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "一次最多结算 " + MAX_LINES + " 种商品");
        }

        ShopAddress address = addressMapper.selectById(req.addressId());
        if (address == null || address.getDeletedAt() != null || !address.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "收货地址不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        ShopPricing.DeliverySlot slot = ShopPricing.resolveSlot(req.slotCode(), now);
        if (slot == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "配送时段已失效，请重新选择");
        }

        int itemsAmount = 0;
        List<ShopOrderItem> rows = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            ShopProduct product = productMapper.selectById(entry.getKey());
            if (product == null || product.getDeletedAt() != null || !"ACTIVE".equals(product.getStatus())) {
                throw new BusinessException(ErrorCode.CONFLICT, "有商品已下架，请返回购物袋调整");
            }
            int quantity = entry.getValue();
            if (productMapper.deductStock(product.getId(), quantity) == 0) {
                throw new BusinessException(ErrorCode.CONFLICT,
                        "「" + product.getName() + "」库存不足，仅剩 " + product.getStock() + " 件");
            }
            int subtotal = product.getPriceCents() * quantity;
            itemsAmount += subtotal;
            rows.add(snapshot(product, quantity, subtotal));
        }

        int deliveryFee = ShopPricing.deliveryFee(itemsAmount);
        ShopOrder order = new ShopOrder();
        order.setOrderNo(ShopPricing.orderNo(now));
        order.setUserId(userId);
        order.setStatus(OrderStatus.PENDING_PAY.name());
        order.setReceiver(address.getReceiver());
        order.setPhone(address.getPhone());
        order.setAddressText(address.getCity()
                + (address.getDistrict() == null || address.getDistrict().isBlank() ? "" : address.getDistrict())
                + address.getDetail());
        order.setDeliverySlot(slot.label());
        order.setRemark(req.remark());
        order.setItemsAmountCents(itemsAmount);
        order.setDeliveryFeeCents(deliveryFee);
        order.setDiscountCents(0);
        order.setPayableCents(ShopPricing.payable(itemsAmount, deliveryFee, 0));
        order.setPayMethod("MOCK");
        orderMapper.insert(order);

        for (ShopOrderItem row : rows) {
            row.setOrderId(order.getId());
            orderItemMapper.insert(row);
        }

        cartMapper.delete(new LambdaQueryWrapper<ShopCartItem>()
                .eq(ShopCartItem::getUserId, userId)
                .in(ShopCartItem::getProductId, quantities.keySet()));

        return detail(userId, order.getId());
    }

    public PageVO<OrderDtos.OrderVO> list(Long userId, String status, int page, int size) {
        return pageOrders(userId, status, page, size);
    }

    public PageVO<OrderDtos.OrderVO> listAll(String status, int page, int size) {
        return pageOrders(null, status, page, size);
    }

    public OrderDtos.OrderVO detail(Long userId, Long id) {
        return toVO(requireOwned(userId, id));
    }

    public OrderDtos.OrderVO detailById(Long id) {
        return toVO(require(id));
    }

    @Transactional
    public OrderDtos.OrderVO pay(Long userId, Long id) {
        ShopOrder order = requireOwned(userId, id);
        OrderStatus status = OrderStatus.of(order.getStatus());
        if (status == null || !status.canPay()) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前订单状态不能支付");
        }
        order.setStatus(OrderStatus.PAID.name());
        order.setPaidAt(LocalDateTime.now());
        orderMapper.updateById(order);
        return toVO(order);
    }

    @Transactional
    public OrderDtos.OrderVO cancel(Long userId, Long id) {
        ShopOrder order = requireOwned(userId, id);
        cancelOrder(order);
        return toVO(order);
    }

    @Transactional
    public OrderDtos.OrderVO confirm(Long userId, Long id) {
        ShopOrder order = requireOwned(userId, id);
        OrderStatus status = OrderStatus.of(order.getStatus());
        if (status == null || !status.canConfirm()) {
            throw new BusinessException(ErrorCode.CONFLICT, "只有配送中的订单可以确认收货");
        }
        order.setStatus(OrderStatus.COMPLETED.name());
        order.setDeliveredAt(LocalDateTime.now());
        orderMapper.updateById(order);
        return toVO(order);
    }

    /** 平台运营推进状态：备货中 → 拣货中 → 配送中 → 已完成；中途可取消并归还库存 */
    @Transactional
    public OrderDtos.OrderVO updateStatusByOps(Long id, String targetRaw) {
        ShopOrder order = require(id);
        OrderStatus current = OrderStatus.of(order.getStatus());
        OrderStatus target = OrderStatus.of(targetRaw);
        if (current == null || target == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "未知的订单状态");
        }
        if (target == OrderStatus.CANCELLED) {
            cancelOrder(order);
            return toVO(order);
        }
        if (current.advance() != target) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "订单不能从「" + current.label() + "」直接变为「" + target.label() + "」");
        }
        order.setStatus(target.name());
        if (target == OrderStatus.COMPLETED) {
            order.setDeliveredAt(LocalDateTime.now());
        }
        orderMapper.updateById(order);
        return toVO(order);
    }

    public long countTodayOrders() {
        return orderMapper.selectCount(new LambdaQueryWrapper<ShopOrder>()
                .ge(ShopOrder::getCreatedAt, LocalDateTime.now().toLocalDate().atStartOfDay()));
    }

    public long countByStatuses(List<OrderStatus> statuses) {
        return orderMapper.selectCount(new LambdaQueryWrapper<ShopOrder>()
                .in(ShopOrder::getStatus, statuses.stream().map(Enum::name).toList()));
    }

    public long countAll() {
        return orderMapper.selectCount(null);
    }

    public long revenueSince(LocalDateTime since) {
        List<ShopOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<ShopOrder>()
                .ge(ShopOrder::getPaidAt, since)
                .ne(ShopOrder::getStatus, OrderStatus.CANCELLED.name()));
        return orders.stream().mapToLong(o -> o.getPayableCents() == null ? 0 : o.getPayableCents()).sum();
    }

    // ---------- 内部 ----------

    private PageVO<OrderDtos.OrderVO> pageOrders(Long userId, String status, int page, int size) {
        int current = Math.max(1, page);
        int pageSize = Math.min(50, Math.max(1, size));
        LambdaQueryWrapper<ShopOrder> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(ShopOrder::getUserId, userId);
        }
        if (status != null && !status.isBlank()) {
            // 支持逗号分隔的状态组，例如「备货中」= PAID,PICKING
            List<String> names = new ArrayList<>();
            for (String raw : status.split(",")) {
                OrderStatus parsed = OrderStatus.of(raw);
                if (parsed == null) {
                    throw new BusinessException(ErrorCode.PARAM_ERROR, "未知的订单状态");
                }
                names.add(parsed.name());
            }
            if (names.size() == 1) {
                wrapper.eq(ShopOrder::getStatus, names.get(0));
            } else {
                wrapper.in(ShopOrder::getStatus, names);
            }
        }
        wrapper.orderByDesc(ShopOrder::getId);
        Page<ShopOrder> result = orderMapper.selectPage(new Page<>(current, pageSize), wrapper);

        Map<Long, List<ShopOrderItem>> items = itemsOf(result.getRecords().stream().map(ShopOrder::getId).toList());
        List<OrderDtos.OrderVO> records = result.getRecords().stream()
                .map(o -> toVO(o, items.getOrDefault(o.getId(), List.of())))
                .toList();
        return PageVO.of(result, records);
    }

    private void cancelOrder(ShopOrder order) {
        OrderStatus status = OrderStatus.of(order.getStatus());
        if (status == null || !status.canCancel()) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前订单状态不能取消");
        }
        for (ShopOrderItem item : itemsOf(order.getId())) {
            productMapper.restoreStock(item.getProductId(), item.getQuantity());
        }
        order.setStatus(OrderStatus.CANCELLED.name());
        order.setCancelledAt(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    private ShopOrder requireOwned(Long userId, Long id) {
        ShopOrder order = require(id);
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    private ShopOrder require(Long id) {
        ShopOrder order = id == null ? null : orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    private Map<Long, Integer> mergeItems(List<OrderDtos.OrderItemReq> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "请选择要结算的商品");
        }
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderDtos.OrderItemReq item : items) {
            if (item.productId() == null || item.quantity() == null || item.quantity() < 1) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "商品数量不正确");
            }
            int merged = quantities.merge(item.productId(), item.quantity(), Integer::sum);
            if (merged > 99) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "单件商品最多 99 件");
            }
        }
        return quantities;
    }

    private ShopOrderItem snapshot(ShopProduct product, int quantity, int subtotal) {
        ShopOrderItem row = new ShopOrderItem();
        row.setProductId(product.getId());
        row.setProductName(product.getName());
        row.setSpec(product.getSpec());
        row.setUnit(product.getUnit());
        row.setIcon(product.getIcon());
        row.setTone(product.getTone() == null ? "mint" : product.getTone());
        row.setPriceCents(product.getPriceCents());
        row.setQuantity(quantity);
        row.setSubtotalCents(subtotal);
        return row;
    }

    private List<ShopOrderItem> itemsOf(Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<ShopOrderItem>()
                .eq(ShopOrderItem::getOrderId, orderId)
                .orderByAsc(ShopOrderItem::getId));
    }

    private Map<Long, List<ShopOrderItem>> itemsOf(List<Long> orderIds) {
        if (orderIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<ShopOrderItem>> grouped = new LinkedHashMap<>();
        for (ShopOrderItem item : orderItemMapper.selectList(new LambdaQueryWrapper<ShopOrderItem>()
                .in(ShopOrderItem::getOrderId, orderIds)
                .orderByAsc(ShopOrderItem::getId))) {
            grouped.computeIfAbsent(item.getOrderId(), k -> new ArrayList<>()).add(item);
        }
        return grouped;
    }

    private OrderDtos.OrderVO toVO(ShopOrder order) {
        return toVO(order, itemsOf(order.getId()));
    }

    private OrderDtos.OrderVO toVO(ShopOrder order, List<ShopOrderItem> rows) {
        List<OrderDtos.OrderItemVO> items = rows.stream()
                .map(i -> new OrderDtos.OrderItemVO(i.getProductId(), i.getProductName(), i.getSpec(),
                        i.getUnit(), i.getIcon(), i.getTone(), i.getPriceCents(), i.getQuantity(),
                        i.getSubtotalCents()))
                .toList();
        int itemCount = items.stream().mapToInt(OrderDtos.OrderItemVO::quantity).sum();
        String preview = items.isEmpty() ? "" : items.get(0).name() + (items.size() > 1 ? " 等" : "");
        return new OrderDtos.OrderVO(order.getId(), order.getOrderNo(), order.getStatus(),
                OrderStatus.labelOf(order.getStatus()), order.getReceiver(), order.getPhone(),
                order.getAddressText(), order.getDeliverySlot(), order.getRemark(),
                order.getItemsAmountCents(), order.getDeliveryFeeCents(), order.getDiscountCents(),
                order.getPayableCents(), itemCount, preview, order.getCreatedAt(), order.getPaidAt(),
                order.getDeliveredAt(), order.getCancelledAt(), items);
    }
}
