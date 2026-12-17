package com.careweave.entity.enums;

public enum NotificationType {
    TASK_ASSIGNED("Task Assigned"),
    TASK_CLAIMED("Task Claimed"),
    TASK_COMPLETED("Task Completed"),
    UPCOMING_REMINDER("Upcoming Reminder"),
    OVERDUE_TASK("Overdue Task"),
    ESCALATION_ALERT("Escalation Alert"),
    PATIENT_HELP_REQUEST("Patient Help Request"),
    AVAILABILITY_UPDATE("Availability Update"),
    PATIENT_CONFIRMATION("Patient Confirmation"),
    WORKSPACE_EVENT("Workspace Update");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
