package com.yuji.shop.cart.controller;

import com.yuji.common.Result;
import com.yuji.common.security.LoginUser;
import com.yuji.shop.cart.dto.CartDtos;
import com.yuji.shop.cart.service.CartService;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shop/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public Result<CartDtos.CartVO> view(@AuthenticationPrincipal LoginUser me) {
        return Result.ok(cartService.view(me.userId()));
    }

    @PostMapping("/items")
    public Result<CartDtos.CartVO> add(@AuthenticationPrincipal LoginUser me,
                                       @Valid @RequestBody CartDtos.AddCartReq req) {
        return Result.ok(cartService.add(me.userId(), req));
    }

    @PutMapping("/items/{id}")
    public Result<CartDtos.CartVO> update(@AuthenticationPrincipal LoginUser me,
                                          @PathVariable Long id,
                                          @Valid @RequestBody CartDtos.UpdateCartReq req) {
        return Result.ok(cartService.updateQuantity(me.userId(), id, req));
    }

    @DeleteMapping("/items/{id}")
    public Result<CartDtos.CartVO> remove(@AuthenticationPrincipal LoginUser me, @PathVariable Long id) {
        return Result.ok(cartService.remove(me.userId(), id));
    }

    @DeleteMapping
    public Result<CartDtos.CartVO> clear(@AuthenticationPrincipal LoginUser me) {
        return Result.ok(cartService.clear(me.userId()));
    }
}
