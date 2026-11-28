package com.yuji.shop.address.controller;

import com.yuji.common.Result;
import com.yuji.common.security.LoginUser;
import com.yuji.shop.address.dto.AddressDtos;
import com.yuji.shop.address.service.AddressService;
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

import java.util.List;

@RestController
@RequestMapping("/api/shop/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    public Result<List<AddressDtos.AddressVO>> list(@AuthenticationPrincipal LoginUser me) {
        return Result.ok(addressService.list(me.userId()));
    }

    @PostMapping
    public Result<AddressDtos.AddressVO> create(@AuthenticationPrincipal LoginUser me,
                                                @Valid @RequestBody AddressDtos.AddressReq req) {
        return Result.ok(addressService.save(me.userId(), null, req));
    }

    @PutMapping("/{id}")
    public Result<AddressDtos.AddressVO> update(@AuthenticationPrincipal LoginUser me,
                                                @PathVariable Long id,
                                                @Valid @RequestBody AddressDtos.AddressReq req) {
        return Result.ok(addressService.save(me.userId(), id, req));
    }

    @PutMapping("/{id}/default")
    public Result<List<AddressDtos.AddressVO>> setDefault(@AuthenticationPrincipal LoginUser me,
                                                          @PathVariable Long id) {
        return Result.ok(addressService.setDefault(me.userId(), id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@AuthenticationPrincipal LoginUser me, @PathVariable Long id) {
        addressService.delete(me.userId(), id);
        return Result.ok();
    }
}
