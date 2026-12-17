package com.careweave.entity.enums;

public enum AvailabilityStatus {
    AVAILABLE("Available", "Ready to coordinate and respond"),
    BUSY("Busy", "Temporarily occupied with another commitment"),
    SLEEPING("Sleeping", "Resting — reach out only for urgent escalations"),
    OFFLINE("Offline", "Not currently on duty");

    private final String displayName;
    private final String description;

    AvailabilityStatus(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
