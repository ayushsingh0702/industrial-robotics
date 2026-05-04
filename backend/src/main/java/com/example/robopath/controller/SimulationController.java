package com.example.robopath.controller;

import com.example.robopath.config.SimulationWebSocketHandler;
import com.example.robopath.model.Position;
import com.example.robopath.service.SimulationEngine;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
public class SimulationController {

    private final SimulationEngine engine;
    private final SimulationWebSocketHandler wsHandler;

    public SimulationController(SimulationEngine engine, SimulationWebSocketHandler wsHandler) {
        this.engine = engine;
        this.wsHandler = wsHandler;
    }

    @GetMapping("/state")
    public Map<String, Object> getState() {
        return engine.getState();
    }

    @PostMapping("/start")
    public Map<String, Object> start(@RequestBody Map<String, Double> payload) {
        if (payload.containsKey("tick_interval")) {
            engine.setTickInterval(payload.get("tick_interval"));
        }
        engine.setRunning(true);
        wsHandler.broadcast(engine.getState());
        return Map.of("ok", true, "running", true);
    }

    @PostMapping("/stop")
    public Map<String, Object> stop() {
        engine.setRunning(false);
        wsHandler.broadcast(engine.getState());
        return Map.of("ok", true, "running", false);
    }

    @PostMapping("/reset")
    public Map<String, Object> reset() {
        engine.reset();
        wsHandler.broadcast(engine.getState());
        return Map.of("ok", true);
    }

    @PostMapping("/assign-task")
    public Map<String, Object> assignTask(@RequestBody AssignTaskRequest request) {
        Position pickup = new Position(request.getRobotPickupX(), request.getRobotPickupY());
        Position drop = new Position(request.getRobotDropX(), request.getRobotDropY());
        engine.assignTask(request.getRobotId(), pickup, drop);
        wsHandler.broadcast(engine.getState());
        return Map.of("ok", true);
    }

    @PostMapping("/scenario/sample")
    public Map<String, Object> loadSample() {
        engine.reset();
        wsHandler.broadcast(engine.getState());
        return Map.of("ok", true);
    }

    @Scheduled(fixedDelay = 100) // Run frequently, but logic checks tickInterval
    public void runTick() {
        if (engine.isRunning()) {
            long now = System.currentTimeMillis();
            if (now - lastTickTime >= (engine.getTickInterval() * 1000)) {
                engine.tick(wsHandler::broadcast);
                lastTickTime = now;
            }
        }
    }

    private long lastTickTime = 0;

    public static class AssignTaskRequest {
        private int robot_id;
        private List<Integer> pickup;
        private List<Integer> drop;

        public int getRobotId() { return robot_id; }
        public void setRobot_id(int robot_id) { this.robot_id = robot_id; }

        public List<Integer> getPickup() { return pickup; }
        public void setPickup(List<Integer> pickup) { this.pickup = pickup; }

        public List<Integer> getDrop() { return drop; }
        public void setDrop(List<Integer> drop) { this.drop = drop; }

        public int getRobotPickupX() { return pickup != null && pickup.size() > 0 ? pickup.get(0) : 0; }
        public int getRobotPickupY() { return pickup != null && pickup.size() > 1 ? pickup.get(1) : 0; }
        public int getRobotDropX() { return drop != null && drop.size() > 0 ? drop.get(0) : 0; }
        public int getRobotDropY() { return drop != null && drop.size() > 1 ? drop.get(1) : 0; }
    }
}
