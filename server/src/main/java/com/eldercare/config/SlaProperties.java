package com.eldercare.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 响应时限（SLA）配置。数值为分钟，按事件等级区分受理与到场两个节点；
 * 真实项目应由机构按本地预案调整，这里给出可直接演示的默认值。
 */
@Data
@Component
@ConfigurationProperties(prefix = "eldercare.sla")
public class SlaProperties {

    private Emergency emergency = new Emergency();
    private Order order = new Order();
    private Followup followup = new Followup();

    @Data
    public static class Emergency {
        private Level urgent = new Level(5, 15);
        private Level important = new Level(15, 30);
        private Level general = new Level(30, 60);
    }

    @Data
    public static class Level {
        /** 上报后多少分钟内必须受理 */
        private int acceptMinutes;
        /** 上报后多少分钟内必须到达现场 */
        private int arriveMinutes;

        public Level() {
        }

        public Level(int acceptMinutes, int arriveMinutes) {
            this.acceptMinutes = acceptMinutes;
            this.arriveMinutes = arriveMinutes;
        }
    }

    @Data
    public static class Order {
        /** 待派单超过多少分钟算超时 */
        private int pendingDispatchMinutes = 30;
        /** 待接单超过多少分钟算超时 */
        private int pendingAcceptMinutes = 20;
    }

    @Data
    public static class Followup {
        /** 计划随访日期超过今天多少天算超时 */
        private int overdueGraceDays = 0;
    }

    public Level levelOf(String levelName) {
        if ("紧急".equals(levelName)) return emergency.getUrgent();
        if ("重要".equals(levelName)) return emergency.getImportant();
        return emergency.getGeneral();
    }
}
