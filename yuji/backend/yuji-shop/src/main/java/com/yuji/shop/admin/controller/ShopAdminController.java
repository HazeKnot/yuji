package com.yuji.shop.admin.controller;

import com.yuji.common.Result;
import com.yuji.common.security.LoginUser;
import com.yuji.shop.admin.dto.ShopAdminDtos;
import com.yuji.shop.admin.service.ShopAdminService;
import com.yuji.shop.order.dto.OrderDtos;
import com.yuji.shop.product.dto.ProductDtos;
import com.yuji.shop.support.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/shop")
@RequiredArgsConstructor
public class ShopAdminController {

    private final ShopAdminService adminService;

    @GetMapping("/overview")
    public Result<ShopAdminDtos.ShopOverviewVO> overview(@AuthenticationPrincipal LoginUser me) {
        return Result.ok(adminService.overview(me));
    }

    @GetMapping("/products")
    public Result<List<ProductDtos.ProductVO>> products(@AuthenticationPrincipal LoginUser me,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Long categoryId) {
        return Result.ok(adminService.products(me, keyword, categoryId));
    }

    @PostMapping("/products")
    public Result<ProductDtos.ProductVO> createProduct(@AuthenticationPrincipal LoginUser me,
                                                       @Valid @RequestBody ShopAdminDtos.ProductReq req) {
        return Result.ok(adminService.saveProduct(me, null, req));
    }

    @PutMapping("/products/{id}")
    public Result<ProductDtos.ProductVO> updateProduct(@AuthenticationPrincipal LoginUser me,
                                                       @PathVariable Long id,
                                                       @Valid @RequestBody ShopAdminDtos.ProductReq req) {
        return Result.ok(adminService.saveProduct(me, id, req));
    }

    @DeleteMapping("/products/{id}")
    public Result<Void> deleteProduct(@AuthenticationPrincipal LoginUser me, @PathVariable Long id) {
        adminService.deleteProduct(me, id);
        return Result.ok();
    }

    @GetMapping("/orders")
    public Result<PageVO<OrderDtos.OrderVO>> orders(@AuthenticationPrincipal LoginUser me,
                                                    @RequestParam(required = false) String status,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size) {
        return Result.ok(adminService.orders(me, status, page, size));
    }

    @GetMapping("/orders/{id}")
    public Result<OrderDtos.OrderVO> order(@AuthenticationPrincipal LoginUser me, @PathVariable Long id) {
        return Result.ok(adminService.order(me, id));
    }

    @PutMapping("/orders/{id}/status")
    public Result<OrderDtos.OrderVO> updateOrderStatus(@AuthenticationPrincipal LoginUser me,
                                                       @PathVariable Long id,
                                                       @Valid @RequestBody ShopAdminDtos.OrderStatusReq req) {
        return Result.ok(adminService.updateOrderStatus(me, id, req.status()));
    }
}
