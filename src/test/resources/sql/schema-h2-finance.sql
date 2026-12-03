-- ============================================================================
-- 模块 D 测试库（H2 MySQL 兼容模式）
-- 说明：单独成文件，不改动全组共用的 sql/schema-h2.sql，避免与其他模块的
--       建表脚本在同一文件里反复修改而冲突。模块 D 的集成测试先执行
--       schema-h2.sql（模块 A 表），再执行本脚本（模块 D 表）。
--       测试库不建跨模块外键，避免模块 A 的 DROP TABLE 受 D 表影响。
-- ============================================================================

DROP TABLE IF EXISTS bill_detail;
DROP TABLE IF EXISTS bill_order;
DROP TABLE IF EXISTS stock_log;
DROP TABLE IF EXISTS inventory_item;

CREATE TABLE inventory_item (
    item_id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku_code          VARCHAR(64)    NOT NULL UNIQUE,
    item_name         VARCHAR(128)   NOT NULL,
    category          TINYINT        NOT NULL,
    spec              VARCHAR(64)    NOT NULL DEFAULT '',
    unit              VARCHAR(16)    NOT NULL,
    unit_price        DECIMAL(10, 2) NOT NULL,
    stock_qty         INT            NOT NULL DEFAULT 0,
    warning_threshold INT            NOT NULL DEFAULT 10,
    status            TINYINT        NOT NULL DEFAULT 1,
    is_deleted        TINYINT        NOT NULL DEFAULT 0,
    version           INT            NOT NULL DEFAULT 0,
    created_at        DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE stock_log (
    log_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id      BIGINT       NOT NULL,
    change_type  TINYINT      NOT NULL,
    change_qty   INT          NOT NULL,
    before_qty   INT          NOT NULL,
    after_qty    INT          NOT NULL,
    ref_biz_type VARCHAR(32)  NOT NULL DEFAULT '',
    ref_biz_id   BIGINT       NULL,
    operator_id  BIGINT       NOT NULL,
    remark       VARCHAR(255) NOT NULL DEFAULT '',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_stock_item FOREIGN KEY (item_id) REFERENCES inventory_item (item_id)
);

CREATE TABLE bill_order (
    bill_id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    bill_no      VARCHAR(32)    NOT NULL UNIQUE,
    owner_id     BIGINT         NOT NULL,
    biz_type     TINYINT        NOT NULL,
    biz_id       BIGINT         NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    pay_status   TINYINT        NOT NULL DEFAULT 0,
    pay_method   TINYINT        NOT NULL DEFAULT 0,
    paid_at      DATETIME       NULL,
    operator_id  BIGINT         NULL,
    created_at   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_biz_source UNIQUE (biz_type, biz_id)
);

CREATE TABLE bill_detail (
    detail_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    bill_id         BIGINT         NOT NULL,
    item_id         BIGINT         NULL,
    fee_name        VARCHAR(128)   NOT NULL,
    unit_price      DECIMAL(10, 2) NOT NULL,
    quantity        INT            NOT NULL,
    subtotal_amount DECIMAL(10, 2) NOT NULL,
    created_at      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_detail_bill FOREIGN KEY (bill_id) REFERENCES bill_order (bill_id),
    CONSTRAINT fk_detail_item FOREIGN KEY (item_id) REFERENCES inventory_item (item_id)
);
