CREATE TABLE doctor_schedule (
    schedule_id     BIGINT NOT NULL AUTO_INCREMENT,
    doctor_id       BIGINT NOT NULL,
    work_date       DATE            NOT NULL,
    time_slot       TINYINT         NOT NULL,
    consult_fee     DECIMAL(10, 2)  NOT NULL DEFAULT 30.00,
    total_quota     INT             NOT NULL,
    remaining_quota INT             NOT NULL,
    status          TINYINT         NOT NULL DEFAULT 1,
    version         INT             NOT NULL DEFAULT 0,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (schedule_id), UNIQUE(doctor_id,work_date,time_slot)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生坐诊排班表';
CREATE TABLE clinic_appointment (
    appt_id         BIGINT NOT NULL AUTO_INCREMENT,
    appt_no         VARCHAR(32)     NOT NULL,
    schedule_id     BIGINT NOT NULL,
    pet_id          BIGINT NOT NULL,
    owner_id        BIGINT NOT NULL,
    chief_complaint VARCHAR(500)    NOT NULL,
    status          TINYINT         NOT NULL DEFAULT 0,
    cancel_reason   VARCHAR(255)    NOT NULL DEFAULT '',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (appt_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门诊挂号预约表';
CREATE TABLE medical_record (
    emr_id         BIGINT NOT NULL AUTO_INCREMENT,
    appt_id        BIGINT NOT NULL,
    pet_id         BIGINT NOT NULL,
    doctor_id      BIGINT NOT NULL,
    diagnosis      TEXT            NOT NULL,
    treatment_plan TEXT            NOT NULL,
    doctor_advice  VARCHAR(500)    NOT NULL DEFAULT '',
    visit_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (emr_id), UNIQUE(appt_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门诊电子病历表';
CREATE TABLE prescription_item (
    presc_id            BIGINT NOT NULL AUTO_INCREMENT,
    emr_id              BIGINT NOT NULL,
    item_id             BIGINT NOT NULL,
    item_name_snapshot  VARCHAR(128)    NOT NULL,
    unit_price_snapshot DECIMAL(10, 2)  NOT NULL,
    quantity            INT             NOT NULL,
    dosage_instruction  VARCHAR(255)    NOT NULL,
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (presc_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子病历处方明细表';
