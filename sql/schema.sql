-- =============================================================
-- 校园快递驿站代取系统 数据库脚本（MySQL 8.0+ / 26.x）
-- 用法：Navicat 新建查询 -> 粘贴本文件 -> 运行
-- 说明：只建库建表，可重复执行；演示数据由程序首次启动自动写入
-- =============================================================

CREATE DATABASE IF NOT EXISTS campus_express
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE campus_express;

-- 1. 用户表（学生 / 驿站工作人员 / 管理员 三类角色共用一张表）
CREATE TABLE IF NOT EXISTS sys_user (
    user_no       VARCHAR(32)  NOT NULL COMMENT '学号 / 工号，登录账号',
    name          VARCHAR(50)  NOT NULL COMMENT '姓名',
    role          VARCHAR(16)  NOT NULL COMMENT 'STUDENT / WORKER / ADMIN',
    phone         VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    password_hash CHAR(64)     NOT NULL COMMENT '密码 SHA-256(盐+明文)',
    credit        INT          NOT NULL DEFAULT 100 COMMENT '信誉分',
    org           VARCHAR(50)  DEFAULT NULL COMMENT '班级 / 所属驿站 / 职务',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_no),
    KEY idx_user_role (role)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '用户表';

-- 2. 包裹表（驿站入库即生成取件码）
CREATE TABLE IF NOT EXISTS parcel (
    id            VARCHAR(20)   NOT NULL COMMENT '包裹编号 P000001',
    tracking_no   VARCHAR(40)   NOT NULL COMMENT '运单号',
    station       VARCHAR(50)   NOT NULL COMMENT '驿站名称',
    shelf_no      VARCHAR(20)   DEFAULT NULL COMMENT '货架位，如 A-12',
    receiver_no   VARCHAR(32)   NOT NULL COMMENT '收件人学号',
    receiver_name VARCHAR(50)   DEFAULT NULL COMMENT '收件人姓名',
    pickup_code   CHAR(6)       NOT NULL COMMENT '6 位取件码',
    weight        DECIMAL(6, 2) NOT NULL DEFAULT 0 COMMENT '重量 kg',
    status        VARCHAR(20)   NOT NULL COMMENT 'IN_STATION/PROXY_ASSIGNED/PICKED/OVERDUE/RETURNED',
    inbound_time  DATETIME      NOT NULL COMMENT '入库时间',
    picked_time   DATETIME      DEFAULT NULL COMMENT '取件时间',
    remark        VARCHAR(200)  DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tracking (tracking_no),
    KEY idx_parcel_receiver (receiver_no),
    KEY idx_parcel_status (status),
    KEY idx_parcel_code (pickup_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '包裹表';

-- 3. 代取委托表
CREATE TABLE IF NOT EXISTS pickup_task (
    id            VARCHAR(20)   NOT NULL COMMENT '委托编号 T00001',
    parcel_id     VARCHAR(20)   NOT NULL COMMENT '包裹编号',
    tracking_no   VARCHAR(40)   DEFAULT NULL COMMENT '运单号（冗余，便于列表展示）',
    publisher_no  VARCHAR(32)   NOT NULL COMMENT '发布人学号',
    taker_no      VARCHAR(32)   DEFAULT NULL COMMENT '接单人学号',
    fee_type      VARCHAR(16)   NOT NULL COMMENT '计费策略：标准/加急/大件',
    reward        DECIMAL(8, 2) NOT NULL DEFAULT 0 COMMENT '酬金（元）',
    status        VARCHAR(20)   NOT NULL COMMENT 'WAITING/ACCEPTED/COMPLETED/CANCELLED',
    note          VARCHAR(200)  DEFAULT NULL COMMENT '备注（如宿舍楼）',
    create_time   DATETIME      NOT NULL COMMENT '发布时间',
    accept_time   DATETIME      DEFAULT NULL COMMENT '接单时间',
    finish_time   DATETIME      DEFAULT NULL COMMENT '完成时间',
    PRIMARY KEY (id),
    KEY idx_task_publisher (publisher_no),
    KEY idx_task_taker (taker_no),
    KEY idx_task_status (status),
    CONSTRAINT fk_task_parcel FOREIGN KEY (parcel_id) REFERENCES parcel (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '代取委托表';

-- 4. 操作日志表
CREATE TABLE IF NOT EXISTS op_log (
    id      BIGINT       NOT NULL AUTO_INCREMENT,
    op_time DATETIME     NOT NULL,
    actor   VARCHAR(32)  DEFAULT NULL COMMENT '操作人账号',
    action  VARCHAR(50)  DEFAULT NULL COMMENT '动作',
    detail  VARCHAR(300) DEFAULT NULL COMMENT '详情',
    PRIMARY KEY (id),
    KEY idx_log_time (op_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '操作日志表';

-- 5. 方便在 Navicat 里直接查看的视图：委托 + 包裹 + 双方姓名
CREATE OR REPLACE VIEW v_task_detail AS
SELECT t.id            AS task_id,
       t.tracking_no,
       p.station,
       p.shelf_no,
       p.pickup_code,
       t.publisher_no,
       pu.name         AS publisher_name,
       t.taker_no,
       tu.name         AS taker_name,
       t.fee_type,
       t.reward,
       t.status,
       t.note,
       t.create_time,
       t.accept_time,
       t.finish_time
FROM pickup_task t
         JOIN parcel p ON p.id = t.parcel_id
         LEFT JOIN sys_user pu ON pu.user_no = t.publisher_no
         LEFT JOIN sys_user tu ON tu.user_no = t.taker_no;

-- =============================================================
-- 演示数据说明
-- 本脚本只负责建库建表（可重复执行），不写业务数据。
-- 8 个演示账号、9 个包裹、4 条委托、6 条日志由程序首次启动时
-- 自动写入（见 db/DemoData.java），所以 Navicat 里跑完脚本后，
-- 直接运行程序即可看到完整数据。
-- =============================================================
