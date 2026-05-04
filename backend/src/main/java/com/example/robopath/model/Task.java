package com.example.robopath.model;

public class Task {
    private int taskId;
    private Position pickup;
    private Position drop;

    public Task() {}

    public Task(int taskId, Position pickup, Position drop) {
        this.taskId = taskId;
        this.pickup = pickup;
        this.drop = drop;
    }

    public int getTaskId() { return taskId; }
    public void setTaskId(int taskId) { this.taskId = taskId; }

    public Position getPickup() { return pickup; }
    public void setPickup(Position pickup) { this.pickup = pickup; }

    public Position getDrop() { return drop; }
    public void setDrop(Position drop) { this.drop = drop; }
}
