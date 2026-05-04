package com.example.robopath.service;

import com.example.robopath.model.Grid;
import com.example.robopath.model.Position;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AStarPlanner {

    public List<Position> findPath(Grid grid, Position start, Position goal) {
        return findPath(grid, start, goal, Collections.emptySet());
    }

    public List<Position> findPath(Grid grid, Position start, Position goal, Set<Position> dynamicObstacles) {
        if (!grid.isWalkable(start.x(), start.y()) || !grid.isWalkable(goal.x(), goal.y())) {
            return Collections.emptyList();
        }

        PriorityQueue<Node> openSet = new PriorityQueue<>();
        Map<Position, Position> cameFrom = new HashMap<>();
        Map<Position, Integer> gScore = new HashMap<>();
        
        openSet.add(new Node(start, 0, heuristic(start, goal)));
        gScore.put(start, 0);

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();

            if (current.position.equals(goal)) {
                return reconstructPath(cameFrom, current.position);
            }

            for (Position neighbor : getNeighbors(current.position, grid, dynamicObstacles)) {
                int tentativeGScore = gScore.get(current.position) + 1;
                if (tentativeGScore < gScore.getOrDefault(neighbor, Integer.MAX_VALUE)) {
                    cameFrom.put(neighbor, current.position);
                    gScore.put(neighbor, tentativeGScore);
                    int fScore = tentativeGScore + heuristic(neighbor, goal);
                    openSet.add(new Node(neighbor, tentativeGScore, fScore));
                }
            }
        }

        return Collections.emptyList();
    }

    private int heuristic(Position a, Position b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }

    private List<Position> getNeighbors(Position p, Grid grid, Set<Position> dynamicObstacles) {
        List<Position> neighbors = new ArrayList<>();
        int[] dx = {0, 0, 1, -1};
        int[] dy = {1, -1, 0, 0};

        for (int i = 0; i < 4; i++) {
            int nx = p.x() + dx[i];
            int ny = p.y() + dy[i];
            if (grid.isWalkable(nx, ny) && !dynamicObstacles.contains(new Position(nx, ny))) {
                neighbors.add(new Position(nx, ny));
            }
        }
        return neighbors;
    }

    private List<Position> reconstructPath(Map<Position, Position> cameFrom, Position current) {
        List<Position> path = new ArrayList<>();
        path.add(current);
        while (cameFrom.containsKey(current)) {
            current = cameFrom.get(current);
            path.add(0, current);
        }
        return path;
    }

    private static class Node implements Comparable<Node> {
        Position position;
        int g;
        int f;

        Node(Position position, int g, int f) {
            this.position = position;
            this.g = g;
            this.f = f;
        }

        @Override
        public int compareTo(Node other) {
            return Integer.compare(this.f, other.f);
        }
    }
}
