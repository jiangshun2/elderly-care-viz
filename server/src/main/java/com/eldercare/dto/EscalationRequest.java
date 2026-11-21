package com.eldercare.dto;

import lombok.Data;

/** 升级通知请求 */
@Data
public class EscalationRequest {
    private String eventId;
    /** 站内 / 电话 / 短信 */
    private String channel;
    private String note;
}
