package com.example.robopath.model;

import java.util.ArrayList;
import java.util.List;

public class Robot {
    private int id;
    private Position position;
    private String color;
    private int priority;

    public static final String STATUS_IDLE = "idle";
    public static final String STATUS_MOVING_TO_PICKUP = "moving_to_pickup";
    public static final String STATUS_PICKING = "picking";
    public static final String STATUS_DELIVERING = "delivering";
    public static final String STATUS_COMPLETED = "completed";

    private String status = STATUS_IDLE;
    private boolean hasPayload = false;
    private List<Position> path = new ArrayList<>();
    private List<Task> tasks = new ArrayList<>();
    private int waitTicks = 0;
    private int urgency = 0; // 0-10

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public Position getPosition() { return position; }
    public void setPosition(Position position) { this.position = position; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isHasPayload() { return hasPayload; }
    public void setHasPayload(boolean hasPayload) { this.hasPayload = hasPayload; }

    public List<Position> getPath() { return path; }
    public void setPath(List<Position> path) { this.path = path; }

    public List<Task> getTasks() { return tasks; }
    public void setTasks(List<Task> tasks) { this.tasks = tasks; }

    public int getWaitTicks() { return waitTicks; }
    public void setWaitTicks(int waitTicks) { this.waitTicks = waitTicks; }

    public int getUrgency() { return urgency; }
    public void setUrgency(int urgency) { this.urgency = urgency; }

    public int calculateDynamicPriority() {
        // Base priority + status bonus + urgency - distance penalty
        int base = 100;
        int statusBonus = hasPayload ? 50 : 0;
        int urgencyBonus = urgency * 10;
        int distancePenalty = 0;

        Position goal = getGoal();
        if (goal != null && position != null) {
            distancePenalty = Math.abs(position.x() - goal.x()) + Math.abs(position.y() - goal.y());
        }

        return base + statusBonus + urgencyBonus - distancePenalty;
    }

    public void assignTask(Task task) {
        this.tasks.clear();
        this.tasks.add(task);
        this.path.clear();
        this.hasPayload = false;
        this.status = STATUS_MOVING_TO_PICKUP;
    }

    public Position getGoal() {
        if (tasks.isEmpty()) return null;
        Task currentTask = tasks.get(0);
        return hasPayload ? currentTask.getDrop() : currentTask.getPickup();
    }

    public Task advanceGoalIfNeeded() {
        if (tasks.isEmpty()) return null;
        Task currentTask = tasks.get(0);

        if (!hasPayload && position.equals(currentTask.getPickup())) {
            hasPayload = true;
            path.clear();
            return null;
        } else if (hasPayload && position.equals(currentTask.getDrop())) {
            hasPayload = false;
            tasks.remove(0);
            path.clear();
            return currentTask;
        }
        return null;
    }
}
