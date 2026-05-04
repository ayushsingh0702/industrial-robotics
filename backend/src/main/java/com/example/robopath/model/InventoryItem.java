package com.example.robopath.model;

public class InventoryItem {
    private String id;
    private String name;
    private Position position;
    private String holderId; // null if at location, else robot id

    public InventoryItem() {}

    public InventoryItem(String id, String name, Position position, String holderId) {
        this.id = id;
        this.name = name;
        this.position = position;
        this.holderId = holderId;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Position getPosition() { return position; }
    public void setPosition(Position position) { this.position = position; }

    public String getHolderId() { return holderId; }
    public void setHolderId(String holderId) { this.holderId = holderId; }
}
