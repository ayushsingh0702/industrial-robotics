package com.example.robopath.service;

import com.example.robopath.model.Position;
import com.example.robopath.model.Robot;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class CollisionResolver {

    public static class ResolveResult {
        public Map<Integer, Position> resolvedMoves;
        public List<Position> sameCellCollisions = new ArrayList<>();
        public List<List<Integer>> edgeCollisions = new ArrayList<>();
    }

    public ResolveResult resolveMoves(List<Robot> robots, Map<Integer, Position> proposed) {
        ResolveResult result = new ResolveResult();
        Map<Integer, Position> finalMoves = new HashMap<>();
        
        // Sort by priority (higher priority first)
        List<Robot> sortedRobots = new ArrayList<>(robots);
        sortedRobots.sort((a, b) -> Integer.compare(b.getPriority(), a.getPriority()));

        Set<Position> occupied = new HashSet<>();
        
        for (Robot r : sortedRobots) {
            Position next = proposed.get(r.getId());
            
            // Check for edge collision (swapping positions)
            boolean edgeCollision = false;
            for (Robot other : robots) {
                if (other.getId() != r.getId() && finalMoves.containsKey(other.getId())) {
                    if (other.getPosition().equals(next) && proposed.get(r.getId()).equals(other.getPosition()) && proposed.get(other.getId()).equals(r.getPosition())) {
                        edgeCollision = true;
                        result.edgeCollisions.add(Arrays.asList(r.getId(), other.getId()));
                        break;
                    }
                }
            }

            if (!edgeCollision && !occupied.contains(next)) {
                finalMoves.put(r.getId(), next);
                occupied.add(next);
            } else {
                // If collision, stay put
                finalMoves.put(r.getId(), r.getPosition());
                occupied.add(r.getPosition());
                if (!edgeCollision) {
                    result.sameCellCollisions.add(next);
                }
            }
        }

        result.resolvedMoves = finalMoves;
        return result;
    }
}
