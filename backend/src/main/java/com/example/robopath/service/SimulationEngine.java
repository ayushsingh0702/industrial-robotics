package com.example.robopath.service;

import com.example.robopath.model.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

@Service
public class SimulationEngine {
    private final AStarPlanner planner;
    private final CollisionResolver collisionResolver;
    private final InventoryService inventoryService;

    private Grid grid;
    private List<Robot> robots;
    private int tickCount = 0;
    private boolean running = false;
    private double tickInterval = 0.5;
    private int totalCollisions = 0;
    private List<Position> lastCollisions = new ArrayList<>();
    private final List<Alert> alerts = new LinkedList<>();

    private final Set<Position> reservedPickups = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final Set<Position> reservedDrops = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private final Map<Position, Integer> heatmap = new ConcurrentHashMap<>();
    private final AtomicInteger taskIdCounter = new AtomicInteger(1000);

    // Getters
    public Grid getGrid() { return grid; }
    public List<Robot> getRobots() { return robots; }
    public int getTickCount() { return tickCount; }
    public boolean isRunning() { return running; }
    public void setRunning(boolean running) { this.running = running; }
    public double getTickInterval() { return tickInterval; }
    public void setTickInterval(double tickInterval) { this.tickInterval = tickInterval; }
    public int getTotalCollisions() { return totalCollisions; }
    public List<Position> getLastCollisions() { return lastCollisions; }
    public List<Alert> getAlerts() { return alerts; }

    public SimulationEngine(AStarPlanner planner, CollisionResolver collisionResolver, InventoryService inventoryService) {
        this.planner = planner;
        this.collisionResolver = collisionResolver;
        this.inventoryService = inventoryService;
        reset();
    }

    private void addAlert(String msg, Alert.Type type) {
        alerts.add(0, new Alert(msg, type, System.currentTimeMillis()));
        if (alerts.size() > 20) alerts.remove(alerts.size() - 1);
    }

    public void reset() {
        this.grid = new Grid(20, 20);
        this.robots = buildSampleRobots(7);
        this.tickCount = 0;
        this.running = false;
        this.tickInterval = 0.5;
        this.totalCollisions = 0;
        this.lastCollisions.clear();
        this.heatmap.clear();
        this.reservedPickups.clear();
        this.reservedDrops.clear();
        this.inventoryService.reset();
        configureDefaultLayout();
    }

    private List<Robot> buildSampleRobots(int count) {
        String[] colors = {"#ef4444", "#3b82f6", "#22c55e", "#f59e0b", "#a855f7", "#14b8a6", "#ec4899"};
        Position[] starts = {
            new Position(1, 1), new Position(18, 1), new Position(1, 18),
            new Position(18, 18), new Position(10, 1), new Position(1, 10), new Position(18, 10)
        };
        List<Robot> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Robot r = new Robot();
            r.setId(i + 1);
            r.setPosition(starts[i % starts.length]);
            r.setColor(colors[i % colors.length]);
            r.setPriority(i);
            list.add(r);
        }
        return list;
    }

    private void configureDefaultLayout() {
        for (int x = 4; x < 16; x++) {
            if (x != 9 && x != 10) {
                grid.setCell(x, 6, CellType.OBSTACLE);
                grid.setCell(x, 13, CellType.OBSTACLE);
            }
        }
        for (int y = 3; y < 17; y++) {
            if (y != 9 && y != 10) {
                grid.setCell(6, y, CellType.OBSTACLE);
                grid.setCell(13, y, CellType.OBSTACLE);
            }
        }
        int[][] pickups = {{2, 2}, {17, 2}, {2, 17}, {17, 17}};
        for (int i = 0; i < pickups.length; i++) {
            Position pos = new Position(pickups[i][0], pickups[i][1]);
            grid.setCell(pos.x(), pos.y(), CellType.PICKUP);
            inventoryService.addItem(new InventoryItem("ITEM-" + (i + 1), "Industrial Part " + (i + 1), pos, null));
        }
        int[][] drops = {{10, 2}, {2, 10}, {17, 10}, {10, 17}};
        for (int[] d : drops) grid.setCell(d[0], d[1], CellType.DROP);
        int[][] waitZones = {{9, 9}, {10, 9}, {9, 10}, {10, 10}};
        for (int[] w : waitZones) grid.setCell(w[0], w[1], CellType.WAIT_ZONE);
    }

    public Task assignTask(int robotId, Position pickup, Position drop) {
        // Allow multiple robots to use the same pickup/drop for visual simulation
        // if (reservedPickups.contains(pickup)) {
        //     throw new IllegalArgumentException("Pickup location already reserved");
        // }
        // if (reservedDrops.contains(drop)) {
        //     throw new IllegalArgumentException("Drop location already reserved");
        // }

        Robot robot = robots.stream().filter(r -> r.getId() == robotId).findFirst().orElse(null);
        if (robot == null) throw new IllegalArgumentException("Robot not found");

        reservedPickups.add(pickup);
        reservedDrops.add(drop);

        Task task = new Task(taskIdCounter.getAndIncrement(), pickup, drop);
        robot.assignTask(task);
        return task;
    }

    public void tick(Consumer<Map<String, Object>> onStateChange) {
        if (!running) return;

        tickCount++;
        Map<Integer, Position> proposedMoves = new HashMap<>();

        // Update priorities
        for (Robot r : robots) {
            r.setPriority(r.calculateDynamicPriority());
        }

        Set<Position> otherRobotPositions = new HashSet<>();
        for (Robot r : robots) otherRobotPositions.add(r.getPosition());

        for (Robot r : robots) {
            Position currentGoal = r.getGoal();
            boolean atGoal = currentGoal != null && r.getPosition().equals(currentGoal);

            if (atGoal) {
                if (!r.isHasPayload()) {
                    r.setStatus(Robot.STATUS_PICKING);
                    InventoryItem item = inventoryService.findItemAt(r.getPosition());
                    if (item != null) {
                        inventoryService.pickItem(item.getId(), "Robot-" + r.getId());
                    }
                } else {
                    r.setStatus(Robot.STATUS_COMPLETED);
                    // Find item held by this robot and drop it
                    inventoryService.getAllItems().stream()
                        .filter(i -> ("Robot-" + r.getId()).equals(i.getHolderId()))
                        .findFirst()
                        .ifPresent(i -> inventoryService.dropItem(i.getId(), r.getPosition()));
                }
            }

            Task completedTask = r.advanceGoalIfNeeded();

            if (completedTask != null) {
                reservedPickups.remove(completedTask.getPickup());
                reservedDrops.remove(completedTask.getDrop());
            }

            Position newGoal = r.getGoal();
            if (newGoal != null) {
                r.setStatus(r.isHasPayload() ? Robot.STATUS_DELIVERING : Robot.STATUS_MOVING_TO_PICKUP);
                // Reroute if blocked or goal changed
                boolean needsReroute = r.getPath().isEmpty() || !r.getPath().get(r.getPath().size()-1).equals(newGoal);

                if (!needsReroute && !r.getPath().isEmpty()) {
                    Position nextStep = r.getPath().get(0);
                    if (otherRobotPositions.contains(nextStep)) {
                        needsReroute = true;
                    }
                }

                if (needsReroute) {
                    otherRobotPositions.remove(r.getPosition());
                    List<Position> path = planner.findPath(grid, r.getPosition(), newGoal, otherRobotPositions);
                    otherRobotPositions.add(r.getPosition());

                    if (path.size() > 1) {
                        r.setPath(new ArrayList<>(path.subList(1, path.size())));
                    } else if (path.isEmpty() && !r.getPosition().equals(newGoal)) {
                        // Truly blocked, stay put
                        r.setPath(new ArrayList<>());
                    }
                }

                if (!r.getPath().isEmpty()) {
                    proposedMoves.put(r.getId(), r.getPath().get(0));
                } else {
                    proposedMoves.put(r.getId(), r.getPosition());
                }
            } else {
                proposedMoves.put(r.getId(), r.getPosition());
            }
        }

        CollisionResolver.ResolveResult result = collisionResolver.resolveMoves(robots, proposedMoves);
        this.lastCollisions = result.sameCellCollisions;

        for (Position p : result.sameCellCollisions) {
            addAlert("Potential collision at " + p + " averted via yielding", Alert.Type.COLLISION);
        }

        for (Robot r : robots) {
            Position next = result.resolvedMoves.get(r.getId());
            boolean moved = !next.equals(r.getPosition());

            if (!moved && r.getGoal() != null) {
                // Robot was forced to stay put, try immediate reroute for next tick
                addAlert("Unit #" + r.getId() + " recalculating path to avoid congestion", Alert.Type.WARNING);
                r.setPath(new ArrayList<>()); // Force recalculation in next tick
            }

            if (moved) {
                r.setPosition(next);
                r.setWaitTicks(0);
                if (!r.getPath().isEmpty() && r.getPath().get(0).equals(next)) {
                    r.getPath().remove(0);
                }
            } else {
                r.setWaitTicks(r.getWaitTicks() + 1);
            }
            heatmap.merge(r.getPosition(), 1, Integer::sum);
        }

        if (onStateChange != null) {
            onStateChange.accept(getState());
        }
    }

    public Map<String, Object> getState() {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("tick", tickCount);
        state.put("running", running);
        state.put("tick_interval", tickInterval);

        Map<String, Object> gridData = new HashMap<>();
        gridData.put("width", grid.getWidth());
        gridData.put("height", grid.getHeight());
        gridData.put("cells", grid.getCells());
        state.put("grid", gridData);

        List<Map<String, Object>> robotData = new ArrayList<>();
        for (Robot r : robots) {
            Map<String, Object> rMap = new LinkedHashMap<>();
            rMap.put("id", r.getId());
            rMap.put("position", r.getPosition());
            rMap.put("color", r.getColor());
            rMap.put("status", r.getStatus());
            rMap.put("has_payload", r.isHasPayload());
            rMap.put("path", r.getPath());
            rMap.put("tasks", r.getTasks());
            robotData.add(rMap);
        }
        state.put("robots", robotData);
        state.put("total_collisions", totalCollisions);
        state.put("collisions", Map.of("same_cell", lastCollisions, "edge", List.of()));

        List<Map<String, Object>> heatData = new ArrayList<>();
        heatmap.forEach((pos, count) -> {
            heatData.add(Map.of("x", pos.x(), "y", pos.y(), "count", count));
        });
        state.put("heatmap", heatData);
        state.put("pending_tasks", List.of());
        state.put("deadlocks", List.of());
        state.put("inventory", inventoryService.getAllItems());
        state.put("alerts", alerts);

        return state;
    }
}
