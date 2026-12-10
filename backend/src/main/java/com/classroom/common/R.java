package com.classroom.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一返回体。
 * 所有 REST 接口必须返回此结构，前端据此判断业务结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class R<T> {

    public static final int CODE_OK = 200;
    public static final int CODE_FAIL = 500;

    private int code;
    private String msg;
    private T data;

    public static <T> R<T> ok() {
        return new R<>(CODE_OK, "success", null);
    }

    public static <T> R<T> ok(T data) {
        return new R<>(CODE_OK, "success", data);
    }

    public static <T> R<T> fail(String msg) {
        return new R<>(CODE_FAIL, msg, null);
    }

    public static <T> R<T> fail(int code, String msg) {
        return new R<>(code, msg, null);
    }
}
