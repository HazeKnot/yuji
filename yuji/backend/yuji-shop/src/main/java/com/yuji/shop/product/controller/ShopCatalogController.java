package com.yuji.shop.product.controller;

import com.yuji.common.Result;
import com.yuji.shop.order.service.ShopOrderService;
import com.yuji.shop.product.dto.ProductDtos;
import com.yuji.shop.product.service.ShopCatalogService;
import com.yuji.shop.support.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/shop")
@RequiredArgsConstructor
public class ShopCatalogController {

    private final ShopCatalogService catalogService;
    private final ShopOrderService orderService;

    @GetMapping("/categories")
    public Result<List<ProductDtos.CategoryVO>> categories() {
        return Result.ok(catalogService.categories());
    }

    @GetMapping("/products")
    public Result<PageVO<ProductDtos.ProductVO>> products(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(catalogService.products(categoryId, keyword, sort, page, size));
    }

    @GetMapping("/products/{id}")
    public Result<ProductDtos.ProductVO> detail(@PathVariable Long id) {
        return Result.ok(catalogService.detail(id));
    }

    @GetMapping("/delivery-slots")
    public Result<List<ProductDtos.SlotVO>> slots() {
        return Result.ok(orderService.slots());
    }
}
