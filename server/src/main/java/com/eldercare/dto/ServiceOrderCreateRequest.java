package com.eldercare.dto;

import lombok.Data;

@Data
public class ServiceOrderCreateRequest {
    private String elderId;
    private String serviceType;
    private String priority;
    private String scheduledTime;
    private String note;
    private String requestKey;
}
