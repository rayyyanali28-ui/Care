package com.careweave.entity.enums;

public enum TaskCategory {
    MEDICATION("Medication", "pill"),
    MEALS_FEEDING("Meals & Feeding", "utensils"),
    WOUND_CARE("Wound Care", "bandaid"),
    VITAL_SIGNS("Vital Signs Monitoring", "heart-pulse"),
    PHYSICAL_THERAPY("Physical Therapy", "activity"),
    PERSONAL_ASSISTANCE("Personal Assistance", "hand-helping"),
    DOCTOR_APPOINTMENT("Doctor Appointments", "stethoscope"),
    GENERAL_CARE("General Care", "clipboard-check");

    private final String displayName;
    private final String icon;

    TaskCategory(String displayName, String icon) {
        this.displayName = displayName;
        this.icon = icon;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getIcon() {
        return icon;
    }
}
