package com.careweave.entity.enums;

public enum RequestPriority {
    NORMAL("Normal"),
    URGENT("Urgent"),
    EMERGENCY("Emergency");

    private final String displayName;

    RequestPriority(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
