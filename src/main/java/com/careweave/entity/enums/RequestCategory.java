package com.careweave.entity.enums;

public enum RequestCategory {
    WATER("Water", "droplets"),
    FOOD("Food / Meal", "utensils"),
    PAIN("Pain or Discomfort", "heart-crack"),
    WALKING_ASSISTANCE("Walking Assistance", "footprints"),
    COMPANIONSHIP("Companionship", "message-circle-heart"),
    EMERGENCY("Emergency Help", "siren"),
    OTHER("Other Assistance", "help-circle");

    private final String displayName;
    private final String icon;

    RequestCategory(String displayName, String icon) {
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
