package com.yuji.shop.support;

/**
 * 订单状态机：待支付 → 备货中 → 拣货中 → 配送中 → 已完成；待支付/备货中/拣货中可取消。
 *
 * <p>状态流转集中在枚举里，服务层不再散落 if-else。
 */
public enum OrderStatus {

    PENDING_PAY("待支付"),
    PAID("备货中"),
    PICKING("拣货中"),
    DELIVERING("配送中"),
    COMPLETED("已完成"),
    CANCELLED("已取消");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static OrderStatus of(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public static String labelOf(String raw) {
        OrderStatus status = of(raw);
        return status == null ? raw : status.label;
    }

    public boolean canPay() {
        return this == PENDING_PAY;
    }

    public boolean canCancel() {
        return this == PENDING_PAY || this == PAID || this == PICKING;
    }

    public boolean canConfirm() {
        return this == DELIVERING;
    }

    /** 运营端推进：PAID → PICKING → DELIVERING → COMPLETED */
    public OrderStatus advance() {
        return switch (this) {
            case PAID -> PICKING;
            case PICKING -> DELIVERING;
            case DELIVERING -> COMPLETED;
            default -> null;
        };
    }
}
