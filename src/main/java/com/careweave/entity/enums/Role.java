package com.careweave.entity.enums;

public enum Role {
    FAMILY_ADMIN("Family Admin / Caregiver"),
    FAMILY_MEMBER("Family Member"),
    PATIENT("Patient");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isCaregiver() {
        return this == FAMILY_ADMIN || this == FAMILY_MEMBER;
    }
}
