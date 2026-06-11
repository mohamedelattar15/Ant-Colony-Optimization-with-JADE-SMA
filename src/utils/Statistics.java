// src/utils/Statistics.java

package utils;

import environment.Position;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Statistics {

    public static class PathUpdate {
        private final double reinforcementFactor;
        private final int confirmationCount;
        private final boolean newBestPath;
        private final boolean confirmedPath;
        private final String bestPathSignature;

        public PathUpdate(double reinforcementFactor, int confirmationCount,
                          boolean newBestPath, boolean confirmedPath, String bestPathSignature) {
            this.reinforcementFactor = reinforcementFactor;
            this.confirmationCount = confirmationCount;
            this.newBestPath = newBestPath;
            this.confirmedPath = confirmedPath;
            this.bestPathSignature = bestPathSignature;
        }

        public double getReinforcementFactor() {
            return reinforcementFactor;
        }

        public int getConfirmationCount() {
            return confirmationCount;
        }

        public boolean isNewBestPath() {
            return newBestPath;
        }

        public boolean isConfirmedPath() {
            return confirmedPath;
        }

        public String getBestPathSignature() {
            return bestPathSignature;
        }
    }

    private double shortestPathFound = Double.MAX_VALUE;
    private List<Position> bestPath = null;
    private String bestPathSignature = null;
    private int confirmationCount = 0;
    private int totalPheromoneCycles = 0;

    private int iterationsSinceImprovement = 0;
    private static final int STAGNATION_THRESHOLD = 300;

    public static final int MEDIUM_THRESHOLD = 2;
    public static final int FULL_THRESHOLD = 3;

    public synchronized PathUpdate recordAntPath(List<Position> path, double distance) {
        List<Position> normalizedPath = normalizePath(path);
        String candidateSignature = buildSignature(normalizedPath);
        boolean newBestPath = false;
        boolean confirmedPath = false;

        totalPheromoneCycles++;

        if (bestPath == null || distance + 1e-9 < shortestPathFound) {
            shortestPathFound = distance;
            bestPath = new ArrayList<>(normalizedPath);
            bestPathSignature = candidateSignature;
            confirmationCount = 1;
            iterationsSinceImprovement = 0;
            newBestPath = true;
        } else if (isConfirmationOfBestPath(normalizedPath, distance, candidateSignature)) {
            confirmationCount++;
            confirmedPath = true;
        }

        return new PathUpdate(
            reinforcementFactorFor(confirmationCount),
            confirmationCount,
            newBestPath,
            confirmedPath,
            bestPathSignature
        );
    }

    public synchronized void tick() {
        iterationsSinceImprovement++;
    }

    public synchronized boolean isStagnating() {
        return shortestPathFound < Double.MAX_VALUE
            && iterationsSinceImprovement >= STAGNATION_THRESHOLD;
    }

    public synchronized void resetStagnation() {
        iterationsSinceImprovement = 0;
        confirmationCount = Math.max(0, confirmationCount - 1);
    }

    public synchronized int getConfirmationCount() {
        return confirmationCount;
    }

    public synchronized List<Position> getBestPath() {
        return bestPath == null ? null : new ArrayList<>(bestPath);
    }

    public synchronized double getShortestPath() {
        return shortestPathFound;
    }

    public synchronized String getBestPathSignature() {
        return bestPathSignature;
    }

    public synchronized boolean matchesCurrentBest(String signature) {
        return signature != null && signature.equals(bestPathSignature);
    }

    private double reinforcementFactorFor(int confirmations) {
        if (confirmations >= FULL_THRESHOLD) {
            return 1.0;
        }
        if (confirmations >= MEDIUM_THRESHOLD) {
            return 0.6;
        }
        return 0.3;
    }

    private boolean isConfirmationOfBestPath(List<Position> path, double distance, String candidateSignature) {
        if (bestPath == null || bestPathSignature == null) {
            return false;
        }

        double maxDistanceGap = Math.max(1.0, shortestPathFound * Constants.DISTANCE_TOLERANCE_RATIO);
        if (Math.abs(distance - shortestPathFound) > maxDistanceGap) {
            return false;
        }

        if (bestPathSignature.equals(candidateSignature)) {
            return true;
        }

        return computeSimilarity(bestPath, path) >= Constants.PATH_SIMILARITY_THRESHOLD;
    }

    private List<Position> normalizePath(List<Position> path) {
        List<Position> normalized = new ArrayList<>();
        Position previous = null;
        for (Position position : path) {
            if (!position.equals(previous)) {
                normalized.add(new Position(position.x, position.y));
                previous = position;
            }
        }
        return normalized;
    }

    private String buildSignature(List<Position> path) {
        StringBuilder builder = new StringBuilder();
        for (Position position : path) {
            if (builder.length() > 0) {
                builder.append("->");
            }
            builder.append(position.x).append(',').append(position.y);
        }
        return builder.toString();
    }

    private double computeSimilarity(List<Position> first, List<Position> second) {
        Set<Position> firstSet = new HashSet<>(first);
        Set<Position> secondSet = new HashSet<>(second);
        int intersection = 0;

        for (Position position : firstSet) {
            if (secondSet.contains(position)) {
                intersection++;
            }
        }

        int referenceSize = Math.max(firstSet.size(), secondSet.size());
        if (referenceSize == 0) {
            return 0.0;
        }

        return (double) intersection / referenceSize;
    }

    public synchronized void printStats() {
        org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(Statistics.class);
        log.info("=== STATISTIQUES COLONIE ===");
        log.info("Chemin le plus court     : {}",
            (shortestPathFound == Double.MAX_VALUE ? "N/A" : String.format("%.2f", shortestPathFound)));
        log.info("Confirmations collectives: {}/{}", confirmationCount, FULL_THRESHOLD);
        log.info("Découvertes enregistrées : {}", totalPheromoneCycles);
        log.info("Stagnation (cycles)      : {}/{}", iterationsSinceImprovement, STAGNATION_THRESHOLD);
        System.out.println("============================");
    }
}
