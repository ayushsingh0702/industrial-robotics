package com.example.robopath.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum CellType {
    EMPTY("empty"),
    OBSTACLE("obstacle"),
    PICKUP("pickup"),
    DROP("drop"),
    WAIT_ZONE("wait_zone");

    private final String value;

    CellType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }
}
