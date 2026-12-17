package com.careweave.entity.enums;

public enum RequestStatus {
    OPEN("Open"),
    ROUTED("Routed to Caregiver"),
    ACCEPTED("Caregiver Accepted"),
    AWAITING_ASSISTANCE("Awaiting Assistance"),
    ESCALATED("Escalated"),
    RESOLVED("Resolved");

    private final String displayName;

    RequestStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
