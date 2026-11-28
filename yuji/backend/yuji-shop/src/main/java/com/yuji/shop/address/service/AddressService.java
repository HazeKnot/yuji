package com.yuji.shop.address.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yuji.common.BusinessException;
import com.yuji.common.ErrorCode;
import com.yuji.shop.address.dto.AddressDtos;
import com.yuji.shop.address.entity.ShopAddress;
import com.yuji.shop.address.mapper.ShopAddressMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressService {

    private static final int MAX_ADDRESSES = 10;

    private final ShopAddressMapper addressMapper;

    public List<AddressDtos.AddressVO> list(Long userId) {
        return addressMapper.selectList(new LambdaQueryWrapper<ShopAddress>()
                        .eq(ShopAddress::getUserId, userId)
                        .isNull(ShopAddress::getDeletedAt)
                        .orderByDesc(ShopAddress::getIsDefault)
                        .orderByDesc(ShopAddress::getId))
                .stream().map(this::toVO).toList();
    }

    public AddressDtos.AddressVO get(Long userId, Long id) {
        return toVO(requireOwned(userId, id));
    }

    @Transactional
    public AddressDtos.AddressVO save(Long userId, Long id, AddressDtos.AddressReq req) {
        ShopAddress address;
        if (id == null) {
            long count = addressMapper.selectCount(new LambdaQueryWrapper<ShopAddress>()
                    .eq(ShopAddress::getUserId, userId)
                    .isNull(ShopAddress::getDeletedAt));
            if (count >= MAX_ADDRESSES) {
                throw new BusinessException(ErrorCode.CONFLICT, "最多保存 " + MAX_ADDRESSES + " 个地址");
            }
            address = new ShopAddress();
            address.setUserId(userId);
        } else {
            address = requireOwned(userId, id);
        }

        boolean makeDefault = Boolean.TRUE.equals(req.isDefault());
        boolean first = id == null && addressMapper.selectCount(new LambdaQueryWrapper<ShopAddress>()
                .eq(ShopAddress::getUserId, userId)
                .isNull(ShopAddress::getDeletedAt)) == 0;
        if (makeDefault || first) {
            clearDefault(userId);
            address.setIsDefault(1);
        } else if (id == null || req.isDefault() != null) {
            // 编辑时只有显式传 false 才取消默认，避免旧客户端漏传字段把默认地址清掉
            address.setIsDefault(0);
        }

        address.setReceiver(req.receiver().trim());
        address.setPhone(req.phone().trim());
        address.setCity(req.city().trim());
        address.setDistrict(req.district() == null ? null : req.district().trim());
        address.setDetail(req.detail().trim());
        address.setTag(req.tag() == null ? null : req.tag().trim());

        if (id == null) {
            addressMapper.insert(address);
        } else {
            addressMapper.updateById(address);
        }
        return toVO(addressMapper.selectById(address.getId()));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        ShopAddress address = requireOwned(userId, id);
        address.setDeletedAt(LocalDateTime.now());
        addressMapper.updateById(address);

        if (Integer.valueOf(1).equals(address.getIsDefault())) {
            ShopAddress next = addressMapper.selectOne(new LambdaQueryWrapper<ShopAddress>()
                    .eq(ShopAddress::getUserId, userId)
                    .isNull(ShopAddress::getDeletedAt)
                    .orderByDesc(ShopAddress::getId)
                    .last("LIMIT 1"));
            if (next != null) {
                next.setIsDefault(1);
                addressMapper.updateById(next);
            }
        }
    }

    @Transactional
    public List<AddressDtos.AddressVO> setDefault(Long userId, Long id) {
        ShopAddress address = requireOwned(userId, id);
        clearDefault(userId);
        address.setIsDefault(1);
        addressMapper.updateById(address);
        return list(userId);
    }

    public ShopAddress requireOwned(Long userId, Long id) {
        ShopAddress address = id == null ? null : addressMapper.selectById(id);
        if (address == null || address.getDeletedAt() != null || !address.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "收货地址不存在");
        }
        return address;
    }

    private void clearDefault(Long userId) {
        ShopAddress patch = new ShopAddress();
        patch.setIsDefault(0);
        addressMapper.update(patch, new LambdaQueryWrapper<ShopAddress>()
                .eq(ShopAddress::getUserId, userId)
                .eq(ShopAddress::getIsDefault, 1));
    }

    private AddressDtos.AddressVO toVO(ShopAddress a) {
        String fullText = a.getCity()
                + (a.getDistrict() == null || a.getDistrict().isBlank() ? "" : a.getDistrict())
                + a.getDetail();
        return new AddressDtos.AddressVO(a.getId(), a.getReceiver(), a.getPhone(), a.getCity(),
                a.getDistrict(), a.getDetail(), a.getTag(), Integer.valueOf(1).equals(a.getIsDefault()), fullText);
    }
}
