package com.example.robopath.model;

import java.util.Arrays;

public class Grid {
    private int width;
    private int height;
    private CellType[][] cells;

    public Grid(int width, int height) {
        this.width = width;
        this.height = height;
        this.cells = new CellType[height][width];
        for (int y = 0; y < height; y++) {
            Arrays.fill(this.cells[y], CellType.EMPTY);
        }
    }

    public int getWidth() { return width; }
    public void setWidth(int width) { this.width = width; }

    public int getHeight() { return height; }
    public void setHeight(int height) { this.height = height; }

    public CellType[][] getCells() { return cells; }
    public void setCells(CellType[][] cells) { this.cells = cells; }

    public void setCell(int x, int y, CellType type) {
        if (x >= 0 && x < width && y >= 0 && y < height) {
            cells[y][x] = type;
        }
    }

    public boolean isWalkable(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) return false;
        return cells[y][x] != CellType.OBSTACLE;
    }
}
