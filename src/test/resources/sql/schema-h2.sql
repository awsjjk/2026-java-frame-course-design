DROP TABLE IF EXISTS sys_audit_log;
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

CREATE TABLE sys_audit_log (
    log_id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    module         VARCHAR(32)  NOT NULL,
    action         VARCHAR(128) NOT NULL,
    user_id        BIGINT       NULL,
    username       VARCHAR(64)  NOT NULL DEFAULT '',
    role_code      VARCHAR(32)  NOT NULL DEFAULT '',
    request_method VARCHAR(16)  NOT NULL DEFAULT '',
    request_uri    VARCHAR(255) NOT NULL DEFAULT '',
    status         VARCHAR(16)  NOT NULL,
    error_message  VARCHAR(500) NOT NULL DEFAULT '',
    cost_ms        BIGINT       NOT NULL DEFAULT 0,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO sys_role (role_id, role_code, role_name, description) VALUES
(1, 'ADMIN',  '系统管理员', '全院最高管理权限与营收报表'),
(2, 'DOCTOR', '执业兽医',   '门诊接诊、病历处方、免疫接种'),
(3, 'STAFF',  '前台与护工', '排班、寄养笼位与照护打卡、库存出入库与收银'),
(4, 'OWNER',  '注册宠主',   '宠物建档、在线挂号、寄养预约、账单支付与评价');
