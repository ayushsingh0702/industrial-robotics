package com.example.robopath.model;

public record Position(int x, int y) {
    @Override
    public String toString() {
        return x + "," + y;
    }
}
