package com.eldercare.common;

import lombok.Data;

/**
 * 统一响应体：{ code, message, data }
 * 前端 axios 拦截器约定 code = 0 或 200 视为成功，并自动解包 data。
 */
@Data
public class R<T> {

    private int code;
    private String message;
    private T data;

    public static <T> R<T> ok(T data) {
        R<T> r = new R<>();
        r.code = 0;
        r.message = "ok";
        r.data = data;
        return r;
    }

    public static <T> R<T> fail(int code, String message) {
        R<T> r = new R<>();
        r.code = code;
        r.message = message;
        r.data = null;
        return r;
    }
}
