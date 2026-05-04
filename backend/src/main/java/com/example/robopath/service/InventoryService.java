package com.example.robopath.service;

import com.example.robopath.model.InventoryItem;
import com.example.robopath.model.Position;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class InventoryService {
    private final Map<String, InventoryItem> items = new ConcurrentHashMap<>();

    public void addItem(InventoryItem item) {
        items.put(item.getId(), item);
    }

    public List<InventoryItem> getAllItems() {
        return new ArrayList<>(items.values());
    }

    public InventoryItem findItemAt(Position pos) {
        return items.values().stream()
                .filter(i -> i.getPosition() != null && i.getPosition().equals(pos) && i.getHolderId() == null)
                .findFirst()
                .orElse(null);
    }

    public void pickItem(String itemId, String robotId) {
        InventoryItem item = items.get(itemId);
        if (item != null) {
            item.setHolderId(robotId);
            item.setPosition(null);
        }
    }

    public void dropItem(String itemId, Position pos) {
        InventoryItem item = items.get(itemId);
        if (item != null) {
            item.setHolderId(null);
            item.setPosition(pos);
        }
    }

    public void reset() {
        items.clear();
    }
}
