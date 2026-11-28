package com.yuji.shop.support;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 她购的计价与配送规则。
 *
 * <p>这些规则做成纯函数，既方便单测，也方便答辩时解释「满多少免配送费、时段怎么生成」。
 */
public final class ShopPricing {

    /** 满 49 元免配送费（分） */
    public static final int FREE_DELIVERY_THRESHOLD_CENTS = 4900;

    /** 基础配送费 5 元（分） */
    public static final int DELIVERY_FEE_CENTS = 500;

    private static final DateTimeFormatter SLOT_TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter SLOT_CODE = DateTimeFormatter.ofPattern("yyyyMMddHH");
    private static final DateTimeFormatter ORDER_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private ShopPricing() {
    }

    public static int deliveryFee(int itemsAmountCents) {
        if (itemsAmountCents <= 0) {
            return 0;
        }
        return itemsAmountCents >= FREE_DELIVERY_THRESHOLD_CENTS ? 0 : DELIVERY_FEE_CENTS;
    }

    public static int payable(int itemsAmountCents, int deliveryFeeCents, int discountCents) {
        int total = itemsAmountCents + deliveryFeeCents - Math.max(0, discountCents);
        return Math.max(0, total);
    }

    /**
     * 生成可选配送时段：尽快送达 + 最近 3 个两小时窗口（09:00–21:00）。
     * 时段的解析与展示都在服务端完成，客户端只传 code，不信任客户端文案。
     */
    public static List<DeliverySlot> slots(LocalDateTime now) {
        List<DeliverySlot> slots = new ArrayList<>();
        LocalDateTime asapStart = now.plusMinutes(30).truncatedTo(ChronoUnit.MINUTES);
        slots.add(new DeliverySlot("ASAP", "尽快送达（约 30 分钟）", asapStart, asapStart.plusMinutes(30)));

        LocalDateTime earliest = now.plusMinutes(60);
        int added = 0;
        for (int dayOffset = 0; dayOffset < 3 && added < 3; dayOffset++) {
            LocalDate date = now.toLocalDate().plusDays(dayOffset);
            for (int hour = 9; hour <= 19 && added < 3; hour += 2) {
                LocalDateTime start = date.atTime(hour, 0);
                if (start.isBefore(earliest)) {
                    continue;
                }
                LocalDateTime end = start.plusHours(2);
                String label = dayLabel(date, now.toLocalDate()) + " "
                        + start.format(SLOT_TIME) + "-" + end.format(SLOT_TIME);
                slots.add(new DeliverySlot("SLOT_" + start.format(SLOT_CODE), label, start, end));
                added++;
            }
        }
        return slots;
    }

    public static DeliverySlot resolveSlot(String code, LocalDateTime now) {
        if (code == null || code.isBlank()) {
            return null;
        }
        return slots(now).stream().filter(s -> s.code().equals(code.trim())).findFirst().orElse(null);
    }

    /** 订单号：SH + 秒级时间 + 8 位随机串，唯一索引兜底 */
    public static String orderNo(LocalDateTime now, String suffix) {
        String tail = suffix == null || suffix.isBlank()
                ? UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase()
                : suffix.toUpperCase();
        return "SH" + now.format(ORDER_TIME) + tail;
    }

    public static String orderNo(LocalDateTime now) {
        return orderNo(now, null);
    }

    private static String dayLabel(LocalDate date, LocalDate today) {
        if (date.equals(today)) {
            return "今天";
        }
        if (date.equals(today.plusDays(1))) {
            return "明天";
        }
        return (date.getMonthValue()) + "月" + date.getDayOfMonth() + "日";
    }

    public record DeliverySlot(String code, String label, LocalDateTime start, LocalDateTime end) {
    }
}
