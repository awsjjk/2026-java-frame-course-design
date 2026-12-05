CREATE DATABASE IF NOT EXISTS petcare_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE petcare_db;

-- ============================================================================
-- 模块 A：用户权限与宠物档案（成员 A）
-- ============================================================================

CREATE TABLE IF NOT EXISTS sys_role (
    role_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色主键ID',
    role_code   VARCHAR(32)     NOT NULL COMMENT '角色编码: ADMIN/DOCTOR/STAFF/OWNER',
    role_name   VARCHAR(64)     NOT NULL COMMENT '角色中文名',
    description VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '角色说明',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (role_id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

CREATE TABLE IF NOT EXISTS sys_user (
    user_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
    role_id       BIGINT UNSIGNED NOT NULL COMMENT '所属角色ID',
    username      VARCHAR(64)     NOT NULL COMMENT '登录账号',
    password_hash VARCHAR(100)    NOT NULL COMMENT 'BCrypt加密密码',
    real_name     VARCHAR(64)     NOT NULL COMMENT '真实姓名',
    phone         VARCHAR(20)     NOT NULL COMMENT '手机号',
    avatar_url    VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '头像相对路径',
    specialty     VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '医生擅长科室/职称（非医生为空）',
    status        TINYINT         NOT NULL DEFAULT 1 COMMENT '状态: 0禁用 1正常',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_phone (phone),
    KEY idx_role_status (role_id, status),
    CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES sys_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

CREATE TABLE IF NOT EXISTS pet_profile (
    pet_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '宠物主键ID',
    owner_id     BIGINT UNSIGNED NOT NULL COMMENT '所属宠主用户ID',
    pet_name     VARCHAR(64)     NOT NULL COMMENT '宠物昵称',
    species      VARCHAR(32)     NOT NULL COMMENT '物种: 猫/狗/异宠',
    breed        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '品种（如布偶猫、柯基）',
    gender       TINYINT         NOT NULL DEFAULT 0 COMMENT '性别: 0未知 1公 2母',
    birth_date   DATE            NULL COMMENT '出生日期',
    weight_kg    DECIMAL(5, 2)   NOT NULL DEFAULT 0.00 COMMENT '体重(kg)',
    is_neutered  TINYINT         NOT NULL DEFAULT 0 COMMENT '是否绝育: 0否 1是',
    allergy_note VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '过敏史与既往病史备注',
    photo_url    VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '宠物照片路径',
    is_deleted   TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0未删 1已删',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (pet_id),
    KEY idx_owner_deleted (owner_id, is_deleted),
    CONSTRAINT fk_pet_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物档案表';

CREATE TABLE IF NOT EXISTS pet_vaccine_record (
    record_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录主键ID',
    pet_id          BIGINT UNSIGNED NOT NULL COMMENT '关联宠物ID',
    vaccine_name    VARCHAR(100)    NOT NULL COMMENT '疫苗或驱虫药名称',
    vaccine_type    TINYINT         NOT NULL COMMENT '类型: 1核心疫苗 2狂犬疫苗 3体内驱虫 4体外驱虫',
    vaccinated_date DATE            NOT NULL COMMENT '实际接种/驱虫日期',
    next_due_date   DATE            NOT NULL COMMENT '下次到期提醒日期',
    batch_no        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '疫苗批号',
    operator_id     BIGINT UNSIGNED NOT NULL COMMENT '操作医生/工作人员ID',
    remark          VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '不良反应或备注',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (record_id),
    KEY idx_pet_next_due (pet_id, next_due_date),
    KEY idx_next_due (next_due_date),
    CONSTRAINT fk_vaccine_pet FOREIGN KEY (pet_id) REFERENCES pet_profile (pet_id),
    CONSTRAINT fk_vaccine_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物免疫与驱虫记录表';

-- ============================================================================
-- 模块 D（前置建表）：药品与耗材基础表
-- ============================================================================

CREATE TABLE IF NOT EXISTS inventory_item (
    item_id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '商品/药品主键ID',
    sku_code          VARCHAR(64)     NOT NULL COMMENT '唯一SKU编码',
    item_name         VARCHAR(128)    NOT NULL COMMENT '品名',
    category          TINYINT         NOT NULL COMMENT '分类: 1处方药 2疫苗驱虫 3医疗耗材 4寄养食品洗护',
    spec              VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '规格',
    unit              VARCHAR(16)     NOT NULL COMMENT '计量单位',
    unit_price        DECIMAL(10, 2)  NOT NULL COMMENT '当前零售单价(元)',
    stock_qty         INT             NOT NULL DEFAULT 0 COMMENT '当前可用库存数量',
    warning_threshold INT             NOT NULL DEFAULT 10 COMMENT '低库存预警阈值',
    status            TINYINT         NOT NULL DEFAULT 1 COMMENT '上下架状态: 0下架 1上架',
    is_deleted        TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0未删 1已删',
    version           INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (item_id),
    UNIQUE KEY uk_sku_code (sku_code),
    KEY idx_category_status (category, status, is_deleted),
    KEY idx_stock_warning (stock_qty, warning_threshold)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='药品与耗材库存表';

CREATE TABLE IF NOT EXISTS stock_log (
    log_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '流水主键ID',
    item_id      BIGINT UNSIGNED NOT NULL COMMENT '关联药品ID',
    change_type  TINYINT         NOT NULL COMMENT '类型: 1采购入库 2处方出库 3盘盈调增 4盘亏报损 5退药回库',
    change_qty   INT             NOT NULL COMMENT '变动数量',
    before_qty   INT             NOT NULL COMMENT '变动前库存',
    after_qty    INT             NOT NULL COMMENT '变动后库存',
    ref_biz_type VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '关联业务类型',
    ref_biz_id   BIGINT UNSIGNED NULL COMMENT '关联业务单ID',
    operator_id  BIGINT UNSIGNED NOT NULL COMMENT '操作人ID',
    remark       VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '变动原因备注',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
    PRIMARY KEY (log_id),
    KEY idx_item_time (item_id, created_at),
    KEY idx_ref_biz (ref_biz_type, ref_biz_id),
    CONSTRAINT fk_stock_item FOREIGN KEY (item_id) REFERENCES inventory_item (item_id),
    CONSTRAINT fk_stock_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='药品出入库流水表';

-- ============================================================================
-- 模块 B：在线挂号与门诊诊疗（成员 B）
-- ============================================================================

CREATE TABLE IF NOT EXISTS doctor_schedule (
    schedule_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '排班主键ID',
    doctor_id       BIGINT UNSIGNED NOT NULL COMMENT '坐诊医生用户ID',
    work_date       DATE            NOT NULL COMMENT '坐诊日期',
    time_slot       TINYINT         NOT NULL COMMENT '时段: 1上午 2下午 3急诊夜班',
    consult_fee     DECIMAL(10, 2)  NOT NULL DEFAULT 30.00 COMMENT '挂号诊疗费(元)',
    total_quota     INT             NOT NULL COMMENT '总号源数',
    remaining_quota INT             NOT NULL COMMENT '剩余可用号源数',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态: 0停诊 1可预约',
    version         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (schedule_id),
    UNIQUE KEY uk_doctor_date_slot (doctor_id, work_date, time_slot),
    KEY idx_work_date_status (work_date, status),
    CONSTRAINT fk_schedule_doctor FOREIGN KEY (doctor_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生坐诊排班表';

CREATE TABLE IF NOT EXISTS clinic_appointment (
    appt_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '预约主键ID',
    appt_no         VARCHAR(32)     NOT NULL COMMENT '业务挂号单号',
    schedule_id     BIGINT UNSIGNED NOT NULL COMMENT '关联排班ID',
    pet_id          BIGINT UNSIGNED NOT NULL COMMENT '就诊宠物ID',
    owner_id        BIGINT UNSIGNED NOT NULL COMMENT '预约宠主ID',
    chief_complaint VARCHAR(500)    NOT NULL COMMENT '主诉症状描述',
    status          TINYINT         NOT NULL DEFAULT 0 COMMENT '状态: 0待就诊 1就诊中 2已完成 3已取消 4已爽约',
    cancel_reason   VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '取消原因',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '挂号时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (appt_id),
    UNIQUE KEY uk_appt_no (appt_no),
    KEY idx_schedule_status (schedule_id, status),
    KEY idx_owner_created (owner_id, created_at),
    KEY idx_pet_id (pet_id),
    CONSTRAINT fk_appt_schedule FOREIGN KEY (schedule_id) REFERENCES doctor_schedule (schedule_id),
    CONSTRAINT fk_appt_pet FOREIGN KEY (pet_id) REFERENCES pet_profile (pet_id),
    CONSTRAINT fk_appt_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门诊挂号预约表';

CREATE TABLE IF NOT EXISTS medical_record (
    emr_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '电子病历主键ID',
    appt_id        BIGINT UNSIGNED NOT NULL COMMENT '关联挂号预约ID',
    pet_id         BIGINT UNSIGNED NOT NULL COMMENT '就诊宠物ID',
    doctor_id      BIGINT UNSIGNED NOT NULL COMMENT '接诊医生ID',
    diagnosis      TEXT            NOT NULL COMMENT '临床诊断结论',
    treatment_plan TEXT            NOT NULL COMMENT '处置与治疗方案',
    doctor_advice  VARCHAR(500)    NOT NULL DEFAULT '' COMMENT '居家护理医嘱',
    visit_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '实际接诊完成时间',
    created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (emr_id),
    UNIQUE KEY uk_appt_id (appt_id),
    KEY idx_pet_visit (pet_id, visit_time),
    KEY idx_doctor_visit (doctor_id, visit_time),
    CONSTRAINT fk_emr_appt FOREIGN KEY (appt_id) REFERENCES clinic_appointment (appt_id),
    CONSTRAINT fk_emr_pet FOREIGN KEY (pet_id) REFERENCES pet_profile (pet_id),
    CONSTRAINT fk_emr_doctor FOREIGN KEY (doctor_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门诊电子病历表';

CREATE TABLE IF NOT EXISTS prescription_item (
    presc_id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '处方明细主键ID',
    emr_id              BIGINT UNSIGNED NOT NULL COMMENT '所属电子病历ID',
    item_id             BIGINT UNSIGNED NOT NULL COMMENT '关联药品/耗材ID',
    item_name_snapshot  VARCHAR(128)    NOT NULL COMMENT '开药时品名快照',
    unit_price_snapshot DECIMAL(10, 2)  NOT NULL COMMENT '开药时单价快照(元)',
    quantity            INT             NOT NULL COMMENT '开具数量',
    dosage_instruction  VARCHAR(255)    NOT NULL COMMENT '用法用量说明',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (presc_id),
    KEY idx_emr_id (emr_id),
    KEY idx_item_id (item_id),
    CONSTRAINT fk_presc_emr FOREIGN KEY (emr_id) REFERENCES medical_record (emr_id),
    CONSTRAINT fk_presc_item FOREIGN KEY (item_id) REFERENCES inventory_item (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子病历处方明细表';

-- ============================================================================
-- 模块 C：宠物寄养与照护服务（成员 C）
-- ============================================================================

CREATE TABLE IF NOT EXISTS boarding_cage (
    cage_id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '笼位主键ID',
    cage_code        VARCHAR(32)     NOT NULL COMMENT '笼位编号',
    room_type        TINYINT         NOT NULL COMMENT '房型: 1猫标间 2猫别墅 3犬标间 4大型犬独立间 5医疗隔离间',
    suitable_species VARCHAR(32)     NOT NULL COMMENT '适用物种: 猫/狗/通用',
    daily_price      DECIMAL(10, 2)  NOT NULL COMMENT '每日寄养单价(元)',
    status           TINYINT         NOT NULL DEFAULT 1 COMMENT '当前物理状态: 0停用维修 1可用 2入住中 3待消毒',
    description      VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '笼位设施与尺寸描述',
    is_deleted       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0未删 1已删',
    created_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (cage_id),
    UNIQUE KEY uk_cage_code (cage_code),
    KEY idx_room_status (room_type, status, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='寄养笼位表';

CREATE TABLE IF NOT EXISTS boarding_order (
    order_id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '寄养订单主键ID',
    order_no             VARCHAR(32)     NOT NULL COMMENT '寄养订单编号',
    cage_id              BIGINT UNSIGNED NOT NULL COMMENT '分配笼位ID',
    pet_id               BIGINT UNSIGNED NOT NULL COMMENT '入住宠物ID',
    owner_id             BIGINT UNSIGNED NOT NULL COMMENT '下单宠主ID',
    check_in_date        DATE            NOT NULL COMMENT '计划入住日期（含）',
    check_out_date       DATE            NOT NULL COMMENT '计划离店日期（不含）',
    actual_checkout_date DATE            NULL COMMENT '实际退房日期',
    daily_price_snapshot DECIMAL(10, 2)  NOT NULL COMMENT '下单时日单价快照(元)',
    estimated_amount     DECIMAL(10, 2)  NOT NULL COMMENT '预估总金额(元)',
    actual_amount        DECIMAL(10, 2)  NULL COMMENT '退房实际结算金额(元)',
    status               TINYINT         NOT NULL DEFAULT 0 COMMENT '状态: 0待入住 1寄养中 2待结算 3已完成 4已取消',
    special_note         VARCHAR(500)    NOT NULL DEFAULT '' COMMENT '饮食习惯与特殊照护叮嘱',
    created_at           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    updated_at           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (order_id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_cage_dates_status (cage_id, status, check_in_date, check_out_date),
    KEY idx_owner_status (owner_id, status),
    KEY idx_pet_id (pet_id),
    CONSTRAINT fk_boarding_cage FOREIGN KEY (cage_id) REFERENCES boarding_cage (cage_id),
    CONSTRAINT fk_boarding_pet FOREIGN KEY (pet_id) REFERENCES pet_profile (pet_id),
    CONSTRAINT fk_boarding_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物寄养订单表';

CREATE TABLE IF NOT EXISTS boarding_care_log (
    log_id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志主键ID',
    order_id        BIGINT UNSIGNED NOT NULL COMMENT '所属寄养订单ID',
    caretaker_id    BIGINT UNSIGNED NOT NULL COMMENT '打卡护工用户ID',
    log_date        DATE            NOT NULL COMMENT '照护记录日期',
    appetite_status TINYINT         NOT NULL DEFAULT 1 COMMENT '进食状态: 1正常 2偏少 3异常',
    stool_status    TINYINT         NOT NULL DEFAULT 1 COMMENT '排便状态: 1正常 2偏软 3异常',
    activity_note   VARCHAR(500)    NOT NULL COMMENT '精神状态、喂食与遛弯记录',
    photo_url       VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '现场照片相对路径',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (log_id),
    KEY idx_order_date (order_id, log_date),
    CONSTRAINT fk_care_order FOREIGN KEY (order_id) REFERENCES boarding_order (order_id),
    CONSTRAINT fk_care_staff FOREIGN KEY (caretaker_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='寄养每日照护日志表';

CREATE TABLE IF NOT EXISTS service_review (
    review_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '评价主键ID',
    order_id      BIGINT UNSIGNED NOT NULL COMMENT '关联寄养订单ID',
    owner_id      BIGINT UNSIGNED NOT NULL COMMENT '评价人ID',
    rating        TINYINT         NOT NULL COMMENT '星级评分: 1~5分',
    content       VARCHAR(500)    NOT NULL DEFAULT '' COMMENT '评价正文',
    reply_content VARCHAR(500)    NOT NULL DEFAULT '' COMMENT '院方客服回复内容',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (review_id),
    UNIQUE KEY uk_review_order (order_id),
    KEY idx_rating (rating),
    CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES boarding_order (order_id),
    CONSTRAINT fk_review_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='寄养服务评价表';

-- ============================================================================
-- 模块 D（账单结算部分）：统一账单与明细（成员 D）
-- ============================================================================

CREATE TABLE IF NOT EXISTS bill_order (
    bill_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '账单主键ID',
    bill_no      VARCHAR(32)     NOT NULL COMMENT '账单编号',
    owner_id     BIGINT UNSIGNED NOT NULL COMMENT '付款宠主ID',
    biz_type     TINYINT         NOT NULL COMMENT '业务来源: 1门诊诊疗 2宠物寄养',
    biz_id       BIGINT UNSIGNED NOT NULL COMMENT '来源业务主键ID',
    total_amount DECIMAL(10, 2)  NOT NULL COMMENT '账单应付总金额(元)',
    pay_status   TINYINT         NOT NULL DEFAULT 0 COMMENT '支付状态: 0待支付 1已支付 2已作废',
    pay_method   TINYINT         NOT NULL DEFAULT 0 COMMENT '支付方式: 0未付 1微信 2支付宝 3现金 4刷卡',
    paid_at      DATETIME        NULL COMMENT '支付完成时间',
    operator_id  BIGINT UNSIGNED NULL COMMENT '收银操作人ID',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生单时间',
    updated_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (bill_id),
    UNIQUE KEY uk_bill_no (bill_no),
    UNIQUE KEY uk_biz_source (biz_type, biz_id),
    KEY idx_owner_status (owner_id, pay_status),
    KEY idx_paid_at (pay_status, paid_at),
    CONSTRAINT fk_bill_owner FOREIGN KEY (owner_id) REFERENCES sys_user (user_id),
    CONSTRAINT fk_bill_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一财务账单表';

CREATE TABLE IF NOT EXISTS bill_detail (
    detail_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '明细主键ID',
    bill_id         BIGINT UNSIGNED NOT NULL COMMENT '所属账单ID',
    item_id         BIGINT UNSIGNED NULL COMMENT '关联药品/耗材ID',
    fee_name        VARCHAR(128)    NOT NULL COMMENT '费用项名称',
    unit_price      DECIMAL(10, 2)  NOT NULL COMMENT '单价(元)',
    quantity        INT             NOT NULL COMMENT '数量或天数',
    subtotal_amount DECIMAL(10, 2)  NOT NULL COMMENT '小计金额',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (detail_id),
    KEY idx_bill_id (bill_id),
    KEY idx_item_id (item_id),
    CONSTRAINT fk_detail_bill FOREIGN KEY (bill_id) REFERENCES bill_order (bill_id),
    CONSTRAINT fk_detail_item FOREIGN KEY (item_id) REFERENCES inventory_item (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账单费用明细表';

-- ============================================================================
-- 公共审计日志表（Spring AOP @AuditLog 落库）
-- ============================================================================

CREATE TABLE IF NOT EXISTS sys_audit_log (
    log_id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '审计日志主键ID',
    module         VARCHAR(32)     NOT NULL COMMENT '业务模块: USER/CLINIC/BOARDING/FINANCE/COMMON',
    action         VARCHAR(128)    NOT NULL COMMENT '操作描述',
    user_id        BIGINT UNSIGNED NULL COMMENT '操作人用户ID（未登录操作可为空）',
    username       VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '操作人用户名快照',
    role_code      VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '操作人角色编码',
    request_method VARCHAR(16)     NOT NULL DEFAULT '' COMMENT 'HTTP请求方法',
    request_uri    VARCHAR(255)    NOT NULL DEFAULT '' COMMENT 'HTTP请求路径',
    status         VARCHAR(16)     NOT NULL COMMENT '执行状态: SUCCESS/FAIL',
    error_message  VARCHAR(500)    NOT NULL DEFAULT '' COMMENT '失败异常摘要',
    cost_ms        BIGINT          NOT NULL DEFAULT 0 COMMENT '接口耗时(毫秒)',
    created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作发生时间',
    PRIMARY KEY (log_id),
    KEY idx_module_status (module, status),
    KEY idx_user_time (user_id, created_at),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统操作审计日志表';

-- ============================================================================
-- 必选初始化种子数据（冻结固定 role_id 1~4）
-- ============================================================================
INSERT INTO sys_role (role_id, role_code, role_name, description) VALUES
(1, 'ADMIN',  '系统管理员', '全院最高管理权限与营收报表'),
(2, 'DOCTOR', '执业兽医',   '门诊接诊、病历处方、免疫接种'),
(3, 'STAFF',  '前台与护工', '排班、寄养笼位与照护打卡、库存出入库与收银'),
(4, 'OWNER',  '注册宠主',   '宠物建档、在线挂号、寄养预约、账单支付与评价');

-- 默认系统管理员账户（admin / 123456，BCrypt $2a$10$ 哈希，默认受保护不可修改）
INSERT IGNORE INTO sys_user (role_id, username, password_hash, real_name, phone, avatar_url, specialty, status) VALUES
(1, 'admin', '$2a$10$L2hZCmhgguhRNedtbPVZxOlK/Lk.ShoHSjEawX4iJOtfSGG5JFlf.', '系统管理员', '13800000000', '', '', 1);
