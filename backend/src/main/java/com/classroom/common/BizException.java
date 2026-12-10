package com.classroom.common;

import lombok.Getter;

/**
 * 业务异常：携带业务错误码，由 GlobalExceptionHandler 统一转换为 R.fail。
 * 只用于可预期的业务失败，不用于系统级错误。
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String msg) {
        this(400, msg);
    }

    public BizException(int code, String msg) {
        super(msg);
        this.code = code;
    }
}
