package com.eldercare.dto;

import lombok.Data;

@Data
public class HealthFollowupActionRequest {
    private String action;
    private String note;
    private String contactTarget;
    private String referralTo;
    private String nextFollowupDate;
}
