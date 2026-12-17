package com.careweave.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WorkspaceSettingsDto {

    @NotBlank(message = "Family name is required")
    @Size(max = 150)
    private String familyName;

    @Size(max = 2000)
    private String careSummary;

    @Min(value = 5, message = "Reminder lead time must be at least 5 minutes")
    @Max(value = 120, message = "Reminder lead time cannot exceed 120 minutes")
    private Integer reminderMinutesBefore = 15;

    @Min(value = 5, message = "Overdue grace period must be at least 5 minutes")
    @Max(value = 180, message = "Overdue grace period cannot exceed 180 minutes")
    private Integer overdueGraceMinutes = 15;

    @Min(value = 1, message = "Request escalation timeout must be at least 1 minute")
    @Max(value = 60, message = "Request escalation timeout cannot exceed 60 minutes")
    private Integer requestEscalationMinutes = 10;
}
