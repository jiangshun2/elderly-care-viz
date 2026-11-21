package com.eldercare.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 数据库聚合结果类型转换工具。
 * MyBatis 把 COUNT 映射为 Long、SUM 映射为 BigDecimal、AVG 映射为 BigDecimal，
 * 前端统一按数字消费，这里做一次收敛，避免序列化出字符串。
 */
public final class Nums {

    private Nums() {
    }

    public static double d(Object v) {
        if (v == null) return 0d;
        if (v instanceof Number n) return n.doubleValue();
        return Double.parseDouble(v.toString());
    }

    public static int i(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.intValue();
        return Integer.parseInt(v.toString());
    }

    /** 保留 1 位小数 */
    public static double r1(Object v) {
        return BigDecimal.valueOf(d(v)).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    /** 保留 0 位小数 */
    public static int r0(Object v) {
        return BigDecimal.valueOf(d(v)).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /** 百分比，分母为 0 时返回 0 */
    public static double pct(double numerator, double denominator) {
        if (denominator == 0) return 0d;
        return r1(numerator / denominator * 100);
    }
}
