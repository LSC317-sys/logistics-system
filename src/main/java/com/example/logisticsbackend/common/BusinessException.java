package com.example.logisticsbackend.common;

import lombok.Getter;

/**
 * 自定义业务异常
 *
 * 用法：throw new BusinessException(403, "无权限操作");
 * 被 GlobalExceptionHandler 统一捕获处理
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        super(message);
        this.code = 500;
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}
