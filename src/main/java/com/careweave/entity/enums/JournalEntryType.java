package com.careweave.entity.enums;

public enum JournalEntryType {
    DAILY_NOTE("Daily Care Note"),
    MEAL("Meal Record"),
    OBSERVATION("Observation"),
    ASSISTANCE("Assistance Provided"),
    TASK_COMPLETION("Task Completion"),
    REQUEST_ACTIVITY("Patient Request");

    private final String displayName;

    JournalEntryType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
