package com.yuji.shop.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yuji.common.BusinessException;
import com.yuji.common.ErrorCode;
import com.yuji.shop.product.dto.ProductDtos;
import com.yuji.shop.product.entity.ShopCategory;
import com.yuji.shop.product.entity.ShopProduct;
import com.yuji.shop.product.mapper.ShopCategoryMapper;
import com.yuji.shop.product.mapper.ShopProductMapper;
import com.yuji.shop.support.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ShopCatalogService {

    private final ShopCategoryMapper categoryMapper;
    private final ShopProductMapper productMapper;

    public List<ProductDtos.CategoryVO> categories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<ShopCategory>()
                        .eq(ShopCategory::getStatus, "ACTIVE")
                        .orderByAsc(ShopCategory::getSortNo)
                        .orderByAsc(ShopCategory::getId))
                .stream()
                .map(c -> new ProductDtos.CategoryVO(c.getId(), c.getName(), c.getIcon()))
                .toList();
    }

    public PageVO<ProductDtos.ProductVO> products(Long categoryId, String keyword, String sort,
                                                  int page, int size) {
        int current = Math.max(1, page);
        int pageSize = Math.min(50, Math.max(1, size));

        LambdaQueryWrapper<ShopProduct> wrapper = new LambdaQueryWrapper<ShopProduct>()
                .eq(ShopProduct::getStatus, "ACTIVE")
                .isNull(ShopProduct::getDeletedAt);
        if (categoryId != null) {
            wrapper.eq(ShopProduct::getCategoryId, categoryId);
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(q -> q.like(ShopProduct::getName, kw)
                    .or().like(ShopProduct::getSubtitle, kw)
                    .or().like(ShopProduct::getBrand, kw));
        }
        switch (sort == null ? "" : sort) {
            case "price_asc" -> wrapper.orderByAsc(ShopProduct::getPriceCents);
            case "price_desc" -> wrapper.orderByDesc(ShopProduct::getPriceCents);
            case "sales" -> wrapper.orderByDesc(ShopProduct::getSoldCount);
            default -> wrapper.orderByAsc(ShopProduct::getSortNo).orderByDesc(ShopProduct::getSoldCount);
        }

        Page<ShopProduct> result = productMapper.selectPage(new Page<>(current, pageSize), wrapper);
        Map<Long, String> categoryNames = categoryNames();
        List<ProductDtos.ProductVO> records = result.getRecords().stream()
                .map(p -> toVO(p, categoryNames.get(p.getCategoryId())))
                .toList();
        return PageVO.of(result, records);
    }

    public ProductDtos.ProductVO detail(Long id) {
        ShopProduct product = requireActive(id);
        return toVO(product, categoryNames().get(product.getCategoryId()));
    }

    public ShopProduct requireActive(Long id) {
        ShopProduct product = id == null ? null : productMapper.selectById(id);
        if (product == null || product.getDeletedAt() != null || !"ACTIVE".equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "商品不存在或已下架");
        }
        return product;
    }

    public Map<Long, String> categoryNames() {
        Map<Long, String> names = new LinkedHashMap<>();
        for (ShopCategory c : categoryMapper.selectList(null)) {
            names.put(c.getId(), c.getName());
        }
        return names;
    }

    public ProductDtos.ProductVO toVO(ShopProduct p, String categoryName) {
        return new ProductDtos.ProductVO(
                p.getId(),
                p.getCategoryId(),
                categoryName,
                p.getName(),
                p.getSubtitle(),
                p.getBrand(),
                p.getSpec(),
                p.getUnit(),
                p.getPriceCents(),
                p.getOriginalPriceCents(),
                p.getStock(),
                p.getSoldCount(),
                p.getIcon(),
                p.getTone() == null ? "mint" : p.getTone(),
                tagsOf(p.getTags()),
                p.getDescription(),
                p.getStatus(),
                p.getSortNo());
    }

    public static List<String> tagsOf(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }

    /** 价格按分存整数，展示层统一格式化为 ¥xx.xx，避免前端各自截断 */
    public static String money(int cents) {
        return String.format("¥%.2f", cents / 100.0);
    }

    public long countActive() {
        return productMapper.selectCount(new LambdaQueryWrapper<ShopProduct>()
                .eq(ShopProduct::getStatus, "ACTIVE")
                .isNull(ShopProduct::getDeletedAt));
    }

    public long countLowStock(int threshold) {
        return productMapper.selectCount(new LambdaQueryWrapper<ShopProduct>()
                .eq(ShopProduct::getStatus, "ACTIVE")
                .isNull(ShopProduct::getDeletedAt)
                .lt(ShopProduct::getStock, threshold));
    }

    public long countByCategory(Long categoryId) {
        return categoryId == null ? 0 : productMapper.selectCount(new LambdaQueryWrapper<ShopProduct>()
                .eq(ShopProduct::getCategoryId, categoryId)
                .isNull(ShopProduct::getDeletedAt));
    }

    public long countAll() {
        return productMapper.selectCount(new LambdaQueryWrapper<ShopProduct>()
                .isNull(ShopProduct::getDeletedAt));
    }

    public List<ShopProduct> allForOps(String keyword, Long categoryId) {
        LambdaQueryWrapper<ShopProduct> wrapper = new LambdaQueryWrapper<ShopProduct>()
                .isNull(ShopProduct::getDeletedAt);
        if (categoryId != null) {
            wrapper.eq(ShopProduct::getCategoryId, categoryId);
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(q -> q.like(ShopProduct::getName, kw)
                    .or().like(ShopProduct::getBrand, kw));
        }
        return productMapper.selectList(wrapper
                .orderByAsc(ShopProduct::getSortNo)
                .orderByDesc(ShopProduct::getId));
    }

    public ShopProduct save(ShopProduct product, Long id) {
        if (id == null) {
            productMapper.insert(product);
        } else {
            productMapper.updateById(product);
        }
        return productMapper.selectById(product.getId());
    }

    public int softDelete(Long id) {
        ShopProduct product = productMapper.selectById(id);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "商品不存在");
        }
        product.setDeletedAt(java.time.LocalDateTime.now());
        product.setStatus("OFF_SHELF");
        return productMapper.updateById(product);
    }

    public ShopCategory requireCategory(Long id) {
        ShopCategory category = id == null ? null : categoryMapper.selectById(id);
        if (category == null || !"ACTIVE".equals(category.getStatus())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "商品分类不存在");
        }
        return category;
    }

    public ShopProduct requireProduct(Long id) {
        ShopProduct product = id == null ? null : productMapper.selectById(id);
        if (product == null || product.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "商品不存在");
        }
        return product;
    }

    public List<ProductDtos.CategoryVO> allCategories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<ShopCategory>()
                        .orderByAsc(ShopCategory::getSortNo))
                .stream()
                .map(c -> new ProductDtos.CategoryVO(c.getId(), c.getName(), c.getIcon()))
                .toList();
    }
}
