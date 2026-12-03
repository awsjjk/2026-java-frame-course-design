DROP TABLE IF EXISTS service_review;
DROP TABLE IF EXISTS boarding_care_log;
DROP TABLE IF EXISTS boarding_order;
DROP TABLE IF EXISTS boarding_cage;

CREATE TABLE boarding_cage (
    cage_id          BIGINT          NOT NULL AUTO_INCREMENT,
    cage_code        VARCHAR(32)     NOT NULL,
    room_type        TINYINT         NOT NULL,
    suitable_species VARCHAR(32)     NOT NULL,
    daily_price      DECIMAL(10, 2)  NOT NULL,
    status           TINYINT         NOT NULL DEFAULT 1,
    description      VARCHAR(255)    NOT NULL DEFAULT '',
    is_deleted       TINYINT         NOT NULL DEFAULT 0,
    created_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (cage_id),
    UNIQUE (cage_code)
);

CREATE TABLE boarding_order (
    order_id             BIGINT          NOT NULL AUTO_INCREMENT,
    order_no             VARCHAR(32)     NOT NULL,
    cage_id              BIGINT          NOT NULL,
    pet_id               BIGINT          NOT NULL,
    owner_id             BIGINT          NOT NULL,
    check_in_date        DATE            NOT NULL,
    check_out_date       DATE            NOT NULL,
    actual_checkout_date DATE            NULL,
    daily_price_snapshot DECIMAL(10, 2)  NOT NULL,
    estimated_amount     DECIMAL(10, 2)  NOT NULL,
    actual_amount        DECIMAL(10, 2)  NULL,
    status               TINYINT         NOT NULL DEFAULT 0,
    special_note         VARCHAR(500)    NOT NULL DEFAULT '',
    created_at           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (order_id),
    UNIQUE (order_no)
);

CREATE TABLE boarding_care_log (
    log_id          BIGINT        NOT NULL AUTO_INCREMENT,
    order_id        BIGINT        NOT NULL,
    caretaker_id    BIGINT        NOT NULL,
    log_date        DATE          NOT NULL,
    appetite_status TINYINT       NOT NULL DEFAULT 1,
    stool_status    TINYINT       NOT NULL DEFAULT 1,
    activity_note   VARCHAR(500)  NOT NULL,
    photo_url       VARCHAR(255)  NOT NULL DEFAULT '',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (log_id)
);

CREATE TABLE service_review (
    review_id     BIGINT        NOT NULL AUTO_INCREMENT,
    order_id      BIGINT        NOT NULL,
    owner_id      BIGINT        NOT NULL,
    rating        TINYINT       NOT NULL,
    content       VARCHAR(500)  NOT NULL DEFAULT '',
    reply_content VARCHAR(500)  NOT NULL DEFAULT '',
    created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (review_id),
    UNIQUE (order_id)
);
