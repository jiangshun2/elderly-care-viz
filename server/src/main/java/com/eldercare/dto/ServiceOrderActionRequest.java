package com.eldercare.dto;

import lombok.Data;

@Data
public class ServiceOrderActionRequest {
    private String action;
    private String staffId;
    private String scheduledTime;
    private String contactTarget;
    private String contactChannel;
    private String contactOutcome;
    private String note;
}
