package com.eldercare.dto;

import lombok.Data;

@Data
public class EmergencyActionRequest {
    private String action;
    private String staffId;
    private String note;
}
