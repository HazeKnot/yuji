-- 平台运营账号（她购商品与订单属于平台级数据，不开放给机构租户）
-- 演示账号：ops001 / org123456 —— 密码与机构演示账号相同，上线前必须改密码
INSERT INTO `user` (phone, password_hash, nickname, role, status, consent_version)
VALUES ('ops001',
        '$2a$10$ZWsXc.ECqjRjd7Cjii8m0uDwS6RMdvg/TsnxyiAv1wC2bjwB.YLv.',
        '育己平台运营',
        'ADMIN',
        'ACTIVE',
        'v1')
ON DUPLICATE KEY UPDATE nickname = VALUES(nickname), role = VALUES(role);
