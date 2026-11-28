package com.yuji.shop.cart.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yuji.common.BusinessException;
import com.yuji.common.ErrorCode;
import com.yuji.shop.cart.dto.CartDtos;
import com.yuji.shop.cart.entity.ShopCartItem;
import com.yuji.shop.cart.mapper.ShopCartItemMapper;
import com.yuji.shop.product.entity.ShopProduct;
import com.yuji.shop.product.mapper.ShopProductMapper;
import com.yuji.shop.support.ShopPricing;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CartService {

    private static final int MAX_QUANTITY = 99;

    private final ShopCartItemMapper cartMapper;
    private final ShopProductMapper productMapper;

    public CartDtos.CartVO view(Long userId) {
        List<ShopCartItem> rows = cartMapper.selectList(new LambdaQueryWrapper<ShopCartItem>()
                .eq(ShopCartItem::getUserId, userId)
                .orderByDesc(ShopCartItem::getUpdatedAt)
                .orderByDesc(ShopCartItem::getId));
        if (rows.isEmpty()) {
            return build(List.of());
        }
        Map<Long, ShopProduct> products = new HashMap<>();
        for (ShopProduct p : productMapper.selectBatchIds(rows.stream().map(ShopCartItem::getProductId).toList())) {
            products.put(p.getId(), p);
        }
        List<CartDtos.CartItemVO> items = new ArrayList<>();
        for (ShopCartItem row : rows) {
            ShopProduct p = products.get(row.getProductId());
            // 商品下架或删除后不再出现在购物袋里，避免用户结算到无法履约的商品
            if (p == null || p.getDeletedAt() != null || !"ACTIVE".equals(p.getStatus())) {
                continue;
            }
            items.add(toVO(row, p));
        }
        return build(items);
    }

    @Transactional
    public CartDtos.CartVO add(Long userId, CartDtos.AddCartReq req) {
        ShopProduct product = requireOnSale(req.productId());
        ShopCartItem existing = cartMapper.selectOne(new LambdaQueryWrapper<ShopCartItem>()
                .eq(ShopCartItem::getUserId, userId)
                .eq(ShopCartItem::getProductId, req.productId()));
        int quantity = req.quantity() + (existing == null ? 0 : existing.getQuantity());
        if (quantity > MAX_QUANTITY) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "单件商品最多 " + MAX_QUANTITY + " 件");
        }
        if (quantity > product.getStock()) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "「" + product.getName() + "」库存仅剩 " + product.getStock() + " 件");
        }
        if (existing == null) {
            ShopCartItem row = new ShopCartItem();
            row.setUserId(userId);
            row.setProductId(req.productId());
            row.setQuantity(quantity);
            cartMapper.insert(row);
        } else {
            existing.setQuantity(quantity);
            cartMapper.updateById(existing);
        }
        return view(userId);
    }

    @Transactional
    public CartDtos.CartVO updateQuantity(Long userId, Long itemId, CartDtos.UpdateCartReq req) {
        ShopCartItem row = requireOwned(userId, itemId);
        ShopProduct product = requireOnSale(row.getProductId());
        if (req.quantity() > product.getStock()) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "「" + product.getName() + "」库存仅剩 " + product.getStock() + " 件");
        }
        row.setQuantity(req.quantity());
        cartMapper.updateById(row);
        return view(userId);
    }

    @Transactional
    public CartDtos.CartVO remove(Long userId, Long itemId) {
        ShopCartItem row = requireOwned(userId, itemId);
        cartMapper.deleteById(row.getId());
        return view(userId);
    }

    @Transactional
    public CartDtos.CartVO clear(Long userId) {
        cartMapper.delete(new LambdaQueryWrapper<ShopCartItem>().eq(ShopCartItem::getUserId, userId));
        return build(List.of());
    }

    private CartDtos.CartVO build(List<CartDtos.CartItemVO> items) {
        int totalQuantity = items.stream().mapToInt(CartDtos.CartItemVO::quantity).sum();
        int itemsAmount = items.stream().mapToInt(CartDtos.CartItemVO::subtotalCents).sum();
        int fee = ShopPricing.deliveryFee(itemsAmount);
        return new CartDtos.CartVO(items, totalQuantity, itemsAmount, fee,
                ShopPricing.payable(itemsAmount, fee, 0), ShopPricing.FREE_DELIVERY_THRESHOLD_CENTS);
    }

    private ShopCartItem requireOwned(Long userId, Long itemId) {
        ShopCartItem row = itemId == null ? null : cartMapper.selectById(itemId);
        if (row == null || !row.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "购物袋里没有这件商品");
        }
        return row;
    }

    private ShopProduct requireOnSale(Long productId) {
        ShopProduct product = productId == null ? null : productMapper.selectById(productId);
        if (product == null || product.getDeletedAt() != null || !"ACTIVE".equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品已下架");
        }
        if (product.getStock() <= 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品暂时缺货");
        }
        return product;
    }

    private CartDtos.CartItemVO toVO(ShopCartItem row, ShopProduct p) {
        return new CartDtos.CartItemVO(row.getId(), p.getId(), p.getName(), p.getSpec(), p.getUnit(),
                p.getPriceCents(), p.getIcon(), p.getTone() == null ? "mint" : p.getTone(),
                row.getQuantity(), p.getPriceCents() * row.getQuantity(), p.getStock());
    }
}
