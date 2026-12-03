DROP TABLE IF EXISTS bill_detail;
DROP TABLE IF EXISTS bill_order;
DROP TABLE IF EXISTS stock_log;
DROP TABLE IF EXISTS inventory_item;
DROP TABLE IF EXISTS pet_vaccine_record;
DROP TABLE IF EXISTS pet_profile;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS sys_role;

CREATE TABLE sys_role (
    role_id     BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_code   VARCHAR(32)  NOT NULL UNIQUE,
    role_name   VARCHAR(64)  NOT NULL,
    description VARCHAR(255) NOT NULL DEFAULT '',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_user (
    user_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id       BIGINT       NOT NULL,
    username      VARCHAR(64)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    real_name     VARCHAR(64)  NOT NULL,
    phone         VARCHAR(20)  NOT NULL UNIQUE,
    avatar_url    VARCHAR(255) NOT NULL DEFAULT '',
    specialty     VARCHAR(128) NOT NULL DEFAULT '',
    status        TINYINT      NOT NULL DEFAULT 1,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES sys_role (role_id)
);

CREATE TABLE pet_profile (
    pet_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id     BIGINT        NOT NULL,
    pet_name     VARCHAR(64)   NOT NULL,
    species      VARCHAR(32)   NOT NULL,
    breed        VARCHAR(64)   NOT NULL DEFAULT '',
    gender       TINYINT       NOT NULL DEFAULT 0,
    birth_date   DATE          NULL,
    weight_kg    DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    is_neutered  TINYINT       NOT NULL DEFAULT 0,
    allergy_note VARCHAR(255)  NOT NULL DEFAULT '',
    photo_url    VARCHAR(255)  NOT NULL DEFAULT '',
    is_deleted   TINYINT       NOT NULL DEFAULT 0,
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pet_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id)
);

CREATE TABLE pet_vaccine_record (
    record_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    pet_id          BIGINT       NOT NULL,
    vaccine_name    VARCHAR(100) NOT NULL,
    vaccine_type    TINYINT      NOT NULL,
    vaccinated_date DATE         NOT NULL,
    next_due_date   DATE         NOT NULL,
    batch_no        VARCHAR(64)  NOT NULL DEFAULT '',
    operator_id     BIGINT       NOT NULL,
    remark          VARCHAR(255) NOT NULL DEFAULT '',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_vaccine_pet FOREIGN KEY (pet_id) REFERENCES pet_profile (pet_id),
    CONSTRAINT fk_vaccine_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id)
);

-- ============================================================================
-- 模块 D：药品库存与财务结算（测试库，H2 MySQL 兼容模式）
-- ============================================================================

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
    CONSTRAINT fk_stock_item FOREIGN KEY (item_id) REFERENCES inventory_item (item_id),
    CONSTRAINT fk_stock_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id)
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
    CONSTRAINT uk_biz_source UNIQUE (biz_type, biz_id),
    CONSTRAINT fk_bill_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id),
    CONSTRAINT fk_bill_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id)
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

INSERT INTO sys_role (role_id, role_code, role_name, description) VALUES
(1, 'ADMIN',  '系统管理员', '全院最高管理权限与营收报表'),
(2, 'DOCTOR', '执业兽医',   '门诊接诊、病历处方、免疫接种'),
(3, 'STAFF',  '前台与护工', '排班、寄养笼位与照护打卡、库存出入库与收银'),
(4, 'OWNER',  '注册宠主',   '宠物建档、在线挂号、寄养预约、账单支付与评价');
