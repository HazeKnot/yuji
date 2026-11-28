package com.yuji.shop.address.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AddressDtos {

    private AddressDtos() {
    }

    public record AddressVO(
            Long id,
            String receiver,
            String phone,
            String city,
            String district,
            String detail,
            String tag,
            boolean isDefault,
            String fullText
    ) {
    }

    public record AddressReq(
            @NotBlank @Size(max = 40) String receiver,
            @NotBlank @Pattern(regexp = "^1\\d{10}$", message = "请填写 11 位手机号") String phone,
            @NotBlank @Size(max = 40) String city,
            @Size(max = 40) String district,
            @NotBlank @Size(max = 200) String detail,
            @Size(max = 20) String tag,
            Boolean isDefault
    ) {
    }
}
