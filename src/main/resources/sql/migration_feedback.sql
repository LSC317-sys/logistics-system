-- ============================================
-- 8. 用户反馈表
-- ============================================
CREATE TABLE IF NOT EXISTS t_feedback (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    title          VARCHAR(200)  NOT NULL COMMENT '反馈标题',
    content        TEXT          NOT NULL COMMENT '反馈内容',
    type           VARCHAR(20)   NOT NULL DEFAULT 'OTHER' COMMENT '类型：SUGGESTION/BUG/COMPLAINT/OTHER',
    submitter_id   BIGINT        NOT NULL COMMENT '提交者ID',
    submitter_role VARCHAR(20)   NOT NULL COMMENT '提交者角色：ADMIN/COURIER/CUSTOMER',
    submitter_name VARCHAR(50)   DEFAULT NULL COMMENT '提交者姓名',
    status         TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0=未处理 1=已处理',
    reply          TEXT          DEFAULT NULL COMMENT '管理员回复',
    create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_submitter (submitter_id, submitter_role),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户反馈表';

-- ============================================
-- 9. 消息通知表
-- ============================================
CREATE TABLE IF NOT EXISTS t_notification (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL COMMENT '接收者ID',
    user_role   VARCHAR(20)  NOT NULL COMMENT '接收者角色：ADMIN/COURIER/CUSTOMER',
    title       VARCHAR(200) NOT NULL COMMENT '通知标题',
    content     VARCHAR(500) DEFAULT NULL COMMENT '通知内容',
    is_read     TINYINT      NOT NULL DEFAULT 0 COMMENT '0=未读 1=已读',
    ref_id      BIGINT       DEFAULT NULL COMMENT '关联反馈ID',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id, user_role, is_read),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息通知表';