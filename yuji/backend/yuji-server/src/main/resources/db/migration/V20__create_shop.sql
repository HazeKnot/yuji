-- 她购 · 女性生活物品外送（类似朴朴超市的即时零售）
-- 设计要点：
-- 1. 金额一律用「分」存整数，避免浮点误差；
-- 2. 下单时把商品名/规格/单价/地址快照进订单，商品改价不影响历史订单；
-- 3. 库存在下单时扣减（条件更新 stock >= quantity），取消订单再归还。

CREATE TABLE shop_category (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(40) NOT NULL COMMENT '分类名',
    icon       VARCHAR(16) NOT NULL DEFAULT '' COMMENT '分类图标（emoji）',
    sort_no    INT         NOT NULL DEFAULT 0,
    status     VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE / HIDDEN',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='她购商品分类';

CREATE TABLE shop_product (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    category_id          BIGINT       NOT NULL,
    name                 VARCHAR(80)  NOT NULL,
    subtitle             VARCHAR(120) NULL COMMENT '一句话卖点',
    brand                VARCHAR(40)  NULL,
    spec                 VARCHAR(60)  NULL COMMENT '规格，如 245mm×10片',
    unit                 VARCHAR(20)  NULL COMMENT '单位，如 盒 / 包',
    price_cents          INT          NOT NULL COMMENT '现价（分）',
    original_price_cents INT          NULL COMMENT '划线价（分）',
    stock                INT          NOT NULL DEFAULT 0,
    sold_count           INT          NOT NULL DEFAULT 0,
    icon                 VARCHAR(16)  NOT NULL DEFAULT '🛍️' COMMENT '商品图标（emoji，演示环境不依赖图片资源）',
    tone                 VARCHAR(20)  NOT NULL DEFAULT 'mint' COMMENT '卡片底色：mint/pink/amber/blue/sand',
    tags                 VARCHAR(120) NULL COMMENT '标签，逗号分隔',
    description          VARCHAR(600) NULL,
    status               VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE / OFF_SHELF',
    sort_no              INT          NOT NULL DEFAULT 0,
    created_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at           DATETIME     NULL,
    PRIMARY KEY (id),
    KEY idx_shop_product_category (category_id),
    KEY idx_shop_product_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='她购商品';

CREATE TABLE shop_address (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    receiver    VARCHAR(40)  NOT NULL,
    phone       VARCHAR(20)  NOT NULL,
    city        VARCHAR(40)  NOT NULL,
    district    VARCHAR(40)  NULL,
    detail      VARCHAR(200) NOT NULL COMMENT '门牌号 / 小区楼栋',
    tag         VARCHAR(20)  NULL COMMENT '家 / 公司 / 其他',
    is_default  TINYINT      NOT NULL DEFAULT 0,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at  DATETIME     NULL,
    PRIMARY KEY (id),
    KEY idx_shop_address_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='她购收货地址';

CREATE TABLE shop_cart_item (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL,
    product_id  BIGINT   NOT NULL,
    quantity    INT      NOT NULL DEFAULT 1,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_shop_cart_user_product (user_id, product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='她购购物袋';

CREATE TABLE shop_order (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    order_no            VARCHAR(32)  NOT NULL,
    user_id             BIGINT       NOT NULL,
    status              VARCHAR(20)  NOT NULL COMMENT 'PENDING_PAY/PAID/PICKING/DELIVERING/COMPLETED/CANCELLED',
    receiver            VARCHAR(40)  NOT NULL,
    phone               VARCHAR(20)  NOT NULL,
    address_text        VARCHAR(260) NOT NULL,
    delivery_slot       VARCHAR(80)  NOT NULL COMMENT '配送时段文案快照',
    remark              VARCHAR(200) NULL,
    items_amount_cents  INT          NOT NULL,
    delivery_fee_cents  INT          NOT NULL DEFAULT 0,
    discount_cents      INT          NOT NULL DEFAULT 0,
    payable_cents       INT          NOT NULL,
    pay_method          VARCHAR(20)  NOT NULL DEFAULT 'MOCK' COMMENT '演示环境为模拟支付',
    paid_at             DATETIME     NULL,
    delivered_at        DATETIME     NULL,
    cancelled_at        DATETIME     NULL,
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_shop_order_no (order_no),
    KEY idx_shop_order_user_status (user_id, status),
    KEY idx_shop_order_created (created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='她购订单';

CREATE TABLE shop_order_item (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    order_id       BIGINT       NOT NULL,
    product_id     BIGINT       NOT NULL,
    product_name   VARCHAR(80)  NOT NULL,
    spec           VARCHAR(60)  NULL,
    unit           VARCHAR(20)  NULL,
    icon           VARCHAR(16)  NOT NULL DEFAULT '🛍️',
    tone           VARCHAR(20)  NOT NULL DEFAULT 'mint',
    price_cents    INT          NOT NULL,
    quantity       INT          NOT NULL,
    subtotal_cents INT          NOT NULL,
    PRIMARY KEY (id),
    KEY idx_shop_order_item_order (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='她购订单明细（商品快照）';
