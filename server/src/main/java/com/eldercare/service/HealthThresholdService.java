package com.eldercare.service;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 健康指标阈值统一服务。
 *
 * 阈值与异常分级来自数据生成脚本，导入重算、日统计与异常明细生成都必须走这里，
 * 避免看板读数与导入口径出现两套算法。
 */
@Service
public class HealthThresholdService {

    /** 指标定义：key 对应 vital_sign 列名，name 用于 vital_abnormal.indicator */
    public record Indicator(String key, String name, String unit) {
    }

    private static final List<Indicator> INDICATORS = List.of(
            new Indicator("sbp", "收缩压", "mmHg"),
            new Indicator("dbp", "舒张压", "mmHg"),
            new Indicator("glu", "空腹血糖", "mmol/L"),
            new Indicator("hr", "心率", "bpm"),
            new Indicator("spo2", "血氧饱和度", "%"),
            new Indicator("bmi", "体重指数", "kg/m²")
    );

    public List<Indicator> indicators() {
        return INDICATORS;
    }

    /** 是否异常：收缩压≥140、舒张压≥90、血糖≥7.0、心率<55或>100、血氧<94、BMI<18.5或≥28 */
    public boolean abnormal(String key, double value) {
        return switch (key) {
            case "sbp" -> value >= 140;
            case "dbp" -> value >= 90;
            case "glu" -> value >= 7.0;
            case "hr" -> value < 55 || value > 100;
            case "spo2" -> value < 94;
            case "bmi" -> value < 18.5 || value >= 28;
            default -> false;
        };
    }

    public int flag(String key, double value) {
        return abnormal(key, value) ? 1 : 0;
    }

    /** 异常程度：严重 / 中度 / 轻度 */
    public String level(String key, double value) {
        return switch (key) {
            case "sbp" -> value >= 160 ? "严重" : value >= 150 ? "中度" : "轻度";
            case "glu" -> value >= 10 ? "严重" : value >= 8.5 ? "中度" : "轻度";
            case "spo2" -> value <= 90 ? "严重" : value <= 92 ? "中度" : "轻度";
            default -> "轻度";
        };
    }
}
