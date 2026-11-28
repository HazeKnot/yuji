package com.yuji.shop.admin.service;

import com.yuji.common.BusinessException;
import com.yuji.common.ErrorCode;
import com.yuji.common.security.LoginUser;
import com.yuji.common.security.Roles;
import com.yuji.shop.admin.dto.ShopAdminDtos;
import com.yuji.shop.order.dto.OrderDtos;
import com.yuji.shop.order.service.ShopOrderService;
import com.yuji.shop.product.dto.ProductDtos;
import com.yuji.shop.product.entity.ShopProduct;
import com.yuji.shop.product.service.ShopCatalogService;
import com.yuji.shop.support.OrderStatus;
import com.yuji.shop.support.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 她购平台运营：商品与订单属于平台级数据，只对 ADMIN 开放。
 *
 * <p>机构租户（ORG）看不到收货地址与订单明细——这是与「机构会员管理」刻意分开的隐私边界。
 */
@Service
@RequiredArgsConstructor
public class ShopAdminService {

    private static final Set<String> PRODUCT_STATUS = Set.of("ACTIVE", "OFF_SHELF");
    private static final Set<String> TONES = Set.of("mint", "pink", "amber", "blue", "sand");

    private final ShopCatalogService catalogService;
    private final ShopOrderService orderService;

    public ShopAdminDtos.ShopOverviewVO overview(LoginUser me) {
        requireOps(me);
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        return new ShopAdminDtos.ShopOverviewVO(
                orderService.countTodayOrders(),
                orderService.revenueSince(todayStart),
                orderService.countByStatuses(List.of(OrderStatus.PENDING_PAY, OrderStatus.PAID,
                        OrderStatus.PICKING)),
                catalogService.countLowStock(10),
                catalogService.countActive(),
                orderService.countAll());
    }

    public List<ProductDtos.ProductVO> products(LoginUser me, String keyword, Long categoryId) {
        requireOps(me);
        var names = catalogService.categoryNames();
        return catalogService.allForOps(keyword, categoryId).stream()
                .map(p -> catalogService.toVO(p, names.get(p.getCategoryId())))
                .collect(Collectors.toList());
    }

    public ProductDtos.ProductVO saveProduct(LoginUser me, Long id, ShopAdminDtos.ProductReq req) {
        requireOps(me);
        var category = catalogService.requireCategory(req.categoryId());
        ShopProduct product = id == null ? new ShopProduct() : catalogService.requireProduct(id);

        String status = req.status() == null || req.status().isBlank()
                ? (product.getStatus() == null ? "ACTIVE" : product.getStatus())
                : req.status().trim().toUpperCase();
        if (!PRODUCT_STATUS.contains(status)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "未知的商品状态");
        }
        String tone = req.tone() == null || req.tone().isBlank() ? "mint" : req.tone().trim();
        if (!TONES.contains(tone)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "未知的商品卡片配色");
        }
        if (req.originalPriceCents() != null && req.originalPriceCents() < req.priceCents()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "划线价不能低于现价");
        }

        product.setCategoryId(category.getId());
        product.setName(req.name().trim());
        product.setSubtitle(trim(req.subtitle()));
        product.setBrand(trim(req.brand()));
        product.setSpec(trim(req.spec()));
        product.setUnit(trim(req.unit()));
        product.setPriceCents(req.priceCents());
        product.setOriginalPriceCents(req.originalPriceCents());
        product.setStock(req.stock());
        product.setIcon(req.icon() == null || req.icon().isBlank() ? "🛍️" : req.icon().trim());
        product.setTone(tone);
        product.setTags(trim(req.tags()));
        product.setDescription(trim(req.description()));
        product.setStatus(status);
        product.setSortNo(req.sortNo() == null ? 0 : req.sortNo());
        if (product.getSoldCount() == null) {
            product.setSoldCount(0);
        }
        ShopProduct saved = catalogService.save(product, id);
        return catalogService.toVO(saved, category.getName());
    }

    public void deleteProduct(LoginUser me, Long id) {
        requireOps(me);
        catalogService.softDelete(id);
    }

    public PageVO<OrderDtos.OrderVO> orders(LoginUser me, String status, int page, int size) {
        requireOps(me);
        return orderService.listAll(status, page, size);
    }

    public OrderDtos.OrderVO order(LoginUser me, Long id) {
        requireOps(me);
        return orderService.detailById(id);
    }

    public OrderDtos.OrderVO updateOrderStatus(LoginUser me, Long id, String status) {
        requireOps(me);
        return orderService.updateStatusByOps(id, status);
    }

    private void requireOps(LoginUser me) {
        if (me == null || !Roles.ADMIN.equals(me.role())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "她购运营仅限平台运营账号");
        }
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
