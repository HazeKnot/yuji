package com.yuji.shop.order.controller;

import com.yuji.common.Result;
import com.yuji.common.security.LoginUser;
import com.yuji.shop.order.dto.OrderDtos;
import com.yuji.shop.order.service.ShopOrderService;
import com.yuji.shop.support.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shop/orders")
@RequiredArgsConstructor
public class ShopOrderController {

    private final ShopOrderService orderService;

    @GetMapping
    public Result<PageVO<OrderDtos.OrderVO>> list(@AuthenticationPrincipal LoginUser me,
                                                  @RequestParam(required = false) String status,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(orderService.list(me.userId(), status, page, size));
    }

    @GetMapping("/{id}")
    public Result<OrderDtos.OrderVO> detail(@AuthenticationPrincipal LoginUser me, @PathVariable Long id) {
        return Result.ok(orderService.detail(me.userId(), id));
    }

    @PostMapping
    public Result<OrderDtos.OrderVO> create(@AuthenticationPrincipal LoginUser me,
                                            @Valid @RequestBody OrderDtos.CreateOrderReq req) {
        return Result.ok(orderService.create(me.userId(), req));
    }

    /** 演示环境为模拟支付：调用即视为支付成功，不接真实支付渠道 */
    @PutMapping("/{id}/pay")
    public Result<OrderDtos.OrderVO> pay(@AuthenticationPrincipal LoginUser me, @PathVariable Long id) {
        return Result.ok(orderService.pay(me.userId(), id));
    }

    @PutMapping("/{id}/cancel")
    public Result<OrderDtos.OrderVO> cancel(@AuthenticationPrincipal LoginUser me, @PathVariable Long id) {
        return Result.ok(orderService.cancel(me.userId(), id));
    }

    @PutMapping("/{id}/confirm")
    public Result<OrderDtos.OrderVO> confirm(@AuthenticationPrincipal LoginUser me, @PathVariable Long id) {
        return Result.ok(orderService.confirm(me.userId(), id));
    }
}
