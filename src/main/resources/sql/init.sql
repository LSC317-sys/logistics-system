-- ============================================
-- 物流配送管理系统 - 建表脚本
-- 适用于 MySQL 8.0+
-- ============================================

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS logistics_db
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE logistics_db;

-- ============================================
-- 1. 用户表（管理员/配送员共用）
-- ============================================
CREATE TABLE IF NOT EXISTS t_user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL COMMENT '用户名',
    password    VARCHAR(255) NOT NULL COMMENT '密码（BCrypt加密）',
    role        VARCHAR(20)  NOT NULL DEFAULT 'COURIER' COMMENT '角色：ADMIN/COURIER',
    real_name   VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0=禁用 1=启用',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_role (role),
    INDEX idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表（管理员/配送员）';

-- ============================================
-- 2. 用户端客户表
-- ============================================
CREATE TABLE IF NOT EXISTS t_user_customer (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    phone       VARCHAR(20)  NOT NULL COMMENT '手机号（登录用）',
    password    VARCHAR(255) NOT NULL COMMENT '密码（BCrypt加密）',
    nickname    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0=禁用 1=启用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE INDEX uk_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户端客户表';

-- ============================================
-- 3. 配送员信息表
-- ============================================
CREATE TABLE IF NOT EXISTS t_courier (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       DEFAULT NULL COMMENT '关联 t_user.id',
    name            VARCHAR(50)  NOT NULL COMMENT '配送员姓名',
    phone           VARCHAR(20)  NOT NULL COMMENT '联系电话',
    status          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1=空闲 2=配送中 3=离线',
    workload        INT          NOT NULL DEFAULT 0 COMMENT '当前负载（订单数）',
    max_workload    INT          NOT NULL DEFAULT 10 COMMENT '最大负载',
    rating          DOUBLE       NOT NULL DEFAULT 5.0 COMMENT '评分（1-5）',
    total_orders    INT          NOT NULL DEFAULT 0 COMMENT '累计配送单数',
    vehicle_type    VARCHAR(20)  DEFAULT '电瓶车' COMMENT '交通工具',
    id_card         VARCHAR(18)  DEFAULT NULL COMMENT '身份证号',
    latitude        DOUBLE       DEFAULT NULL COMMENT '当前纬度',
    longitude       DOUBLE       DEFAULT NULL COMMENT '当前经度',
    location_update_time DATETIME DEFAULT NULL COMMENT '位置更新时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_status (status),
    INDEX idx_user_id (user_id),
    INDEX idx_location (status, latitude, longitude)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配送员信息表';

-- ============================================
-- 4. 订单表
-- ============================================
CREATE TABLE IF NOT EXISTS t_order (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no          VARCHAR(32)  NOT NULL COMMENT '订单号',
    -- 发货人信息
    sender_name       VARCHAR(50)  NOT NULL COMMENT '发货人姓名',
    sender_phone      VARCHAR(20)  NOT NULL COMMENT '发货人电话',
    sender_address    VARCHAR(255) NOT NULL COMMENT '发货地址',
    sender_lng        DOUBLE       DEFAULT NULL COMMENT '发货经度',
    sender_lat        DOUBLE       DEFAULT NULL COMMENT '发货纬度',
    -- 收货人信息
    receiver_name     VARCHAR(50)  NOT NULL COMMENT '收货人姓名',
    receiver_phone    VARCHAR(20)  NOT NULL COMMENT '收货人电话',
    receiver_address  VARCHAR(255) NOT NULL COMMENT '收货地址',
    receiver_lng      DOUBLE       DEFAULT NULL COMMENT '收货经度',
    receiver_lat      DOUBLE       DEFAULT NULL COMMENT '收货纬度',
    -- 货物信息
    goods_name        VARCHAR(100) DEFAULT NULL COMMENT '货物名称',
    -- 物流信息
    status            TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0=待取件 1=待派单 2=配送中 3=已签收 4=异常',
    courier_id        BIGINT       DEFAULT NULL COMMENT '配送员ID',
    courier_name      VARCHAR(50)  DEFAULT NULL COMMENT '配送员姓名',
    priority          INT          DEFAULT 0 COMMENT '优先级',
    expected_time     VARCHAR(50)  DEFAULT NULL COMMENT '期望送达时间',
    -- 取件信息
    pickup_address    VARCHAR(255) DEFAULT NULL COMMENT '取件地址',
    pickup_lng        DOUBLE       DEFAULT NULL COMMENT '取件经度',
    pickup_lat        DOUBLE       DEFAULT NULL COMMENT '取件纬度',
    estimated_distance INT         DEFAULT NULL COMMENT '预估距离（米）',
    -- 客户关联
    customer_id       BIGINT       DEFAULT NULL COMMENT '下单用户ID（t_user_customer.id）',
    -- 时间
    create_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    dispatch_time     DATETIME     DEFAULT NULL COMMENT '派单时间',
    sign_time         DATETIME     DEFAULT NULL COMMENT '签收时间',
    -- 逻辑删除
    deleted           TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删 1=已删',
    -- 索引
    INDEX idx_order_no (order_no),
    INDEX idx_status (status),
    INDEX idx_courier_id (courier_id),
    INDEX idx_customer_id (customer_id),
    INDEX idx_create_time (create_time),
    INDEX idx_status_create_time (status, create_time),
    INDEX idx_courier_status (courier_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';

-- ============================================
-- 5. 配送轨迹表
-- ============================================
CREATE TABLE IF NOT EXISTS t_delivery_track (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT       NOT NULL COMMENT '订单ID',
    courier_id    BIGINT       NOT NULL COMMENT '配送员ID',
    latitude      DOUBLE       NOT NULL COMMENT '纬度',
    longitude     DOUBLE       NOT NULL COMMENT '经度',
    speed         DOUBLE       DEFAULT NULL COMMENT '速度（km/h）',
    status_desc   VARCHAR(100) DEFAULT NULL COMMENT '状态描述',
    track_time    DATETIME     NOT NULL COMMENT '轨迹时间',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_order_id (order_id),
    INDEX idx_courier_id (courier_id),
    INDEX idx_track_time (track_time),
    INDEX idx_courier_time (courier_id, track_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配送轨迹表';

-- ============================================
-- 6. 签收记录表
-- ============================================
CREATE TABLE IF NOT EXISTS t_sign_record (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id        BIGINT       NOT NULL COMMENT '订单ID',
    courier_id      BIGINT       NOT NULL COMMENT '配送员ID',
    receiver_name   VARCHAR(50)  NOT NULL COMMENT '签收人姓名',
    receiver_phone  VARCHAR(20)  DEFAULT NULL COMMENT '签收人电话',
    sign_type       VARCHAR(20)  DEFAULT '本人签收' COMMENT '签收类型',
    signature_url   VARCHAR(255) DEFAULT NULL COMMENT '签名图片URL',
    remark          VARCHAR(255) DEFAULT NULL COMMENT '备注',
    latitude        DOUBLE       DEFAULT NULL COMMENT '签收纬度',
    longitude       DOUBLE       DEFAULT NULL COMMENT '签收经度',
    sign_time       DATETIME     NOT NULL COMMENT '签收时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_order_id (order_id),
    INDEX idx_courier_id (courier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='签收记录表';

-- ============================================
-- 7. 异常订单表
-- ============================================
CREATE TABLE IF NOT EXISTS t_exception_order (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id        BIGINT       NOT NULL COMMENT '订单ID',
    courier_id      BIGINT       DEFAULT NULL COMMENT '配送员ID',
    exception_type  VARCHAR(50)  NOT NULL COMMENT '异常类型',
    exception_desc  VARCHAR(500) NOT NULL COMMENT '异常描述',
    exception_time  DATETIME     NOT NULL COMMENT '异常发生时间',
    status          TINYINT      NOT NULL DEFAULT 0 COMMENT '处理状态：0=待处理 1=已处理',
    handle_result   VARCHAR(500) DEFAULT NULL COMMENT '处理结果',
    handle_time     DATETIME     DEFAULT NULL COMMENT '处理时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_order_id (order_id),
    INDEX idx_status (status),
    INDEX idx_courier_id (courier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='异常订单表';

-- ============================================
-- 初始化数据
-- ============================================

-- 默认管理员账号（密码: admin123）
INSERT INTO t_user (username, password, role, real_name, phone, status) VALUES
('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ADMIN', '系统管理员', '13800000000', 1)
ON DUPLICATE KEY UPDATE username=username;

-- 默认配送员账号（密码: 123456）
INSERT INTO t_user (username, password, role, real_name, phone, status) VALUES
('courier1', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', 'COURIER', '配送员小李', '13900000001', 1),
('courier2', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', 'COURIER', '配送员小王', '13900000002', 1)
ON DUPLICATE KEY UPDATE username=username;
