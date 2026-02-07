package com.coffeeshop.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DrinkType {

    ESPRESSO("Espresso", 2),
    AMERICANO("Americano", 2),
    LATTE("Latte", 4),
    CAPPUCCINO("Cappuccino", 4),
    MOCHA("Mocha", 6),
    COLD_BREW("Cold Brew", 1);

    private final String displayName;
    private final int prepTimeMinutes;

    DrinkType(String displayName, int prepTimeMinutes) {
        this.displayName = displayName;
        this.prepTimeMinutes = prepTimeMinutes;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getPrepTimeMinutes() {
        return prepTimeMinutes;
    }

    @JsonCreator
    public static DrinkType fromValue(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();
        for (DrinkType type : values()) {
            if (type.name().equalsIgnoreCase(normalized)
                    || type.displayName.equalsIgnoreCase(normalized)) {
                return type;
            }
        }

        throw new IllegalArgumentException("Unknown drink type: " + value);
    }

    @JsonValue
    public String toValue() {
        return displayName;
    }
}
