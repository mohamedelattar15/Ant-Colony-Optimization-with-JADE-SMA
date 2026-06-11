// src/environment/Grid.java

package environment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import utils.Constants;
import utils.Statistics;

public class Grid {
    private final double[][] pheromones;
    private final Position nestPosition;
    private final Position foodPosition;
    private final Map<String, Position> antPositions;
    private List<Position> bestPath = new ArrayList<>();

    public Grid() {
        pheromones = new double[Constants.GRID_WIDTH][Constants.GRID_HEIGHT];
        for (int i = 0; i < Constants.GRID_WIDTH; i++) {
            for (int j = 0; j < Constants.GRID_HEIGHT; j++) {
                pheromones[i][j] = 0.0;
            }
        }

        this.nestPosition = new Position(Constants.NEST_X, Constants.NEST_Y);
        this.foodPosition = new Position(Constants.FOOD_X, Constants.FOOD_Y);
        this.antPositions = new ConcurrentHashMap<>();
    }

    public synchronized void resetPheromones() {
        for (int i = 0; i < Constants.GRID_WIDTH; i++) {
            for (int j = 0; j < Constants.GRID_HEIGHT; j++) {
                pheromones[i][j] = 0.0;
            }
        }
    }

    public synchronized void addPheromone(Position pos, double amount) {
        if (isValid(pos)) {
            pheromones[pos.x][pos.y] += amount;
            if (pheromones[pos.x][pos.y] > 100) {
                pheromones[pos.x][pos.y] = 100;
            }
        }
    }

    /** ✅ OPTIMISATION : évaporation avec cache du pathSet */
    private Set<String> cachedPathSet = new HashSet<>();
    private int cachedConfirmationCount = -1;

    public synchronized void evaporateDifferentiated(List<Position> confirmedPath, int confirmationCount) {
        double baseRho = utils.SimulationRuntimeControl.getEvaporationRate();
        double rhoConfirmed = Math.min(baseRho * 0.25, 0.01); // 25% du taux de base pour chemins confirmés
        double rhoUnconfirmed = Math.min(baseRho * 2.0, 0.1); // 2x le taux de base pour le bruit

        if (confirmedPath == null || confirmationCount < Statistics.MEDIUM_THRESHOLD) {
            for (int i = 0; i < Constants.GRID_WIDTH; i++) {
                for (int j = 0; j < Constants.GRID_HEIGHT; j++) {
                    double val = pheromones[i][j];
                    if (val > 0.01) {
                        pheromones[i][j] = val * (1 - rhoUnconfirmed);
                    }
                }
            }
            return;
        }

        if (confirmationCount != cachedConfirmationCount) {
            cachedPathSet.clear();
            for (Position pos : confirmedPath) {
                cachedPathSet.add(pos.x + "," + pos.y);
            }
            cachedConfirmationCount = confirmationCount;
        }

        for (int i = 0; i < Constants.GRID_WIDTH; i++) {
            for (int j = 0; j < Constants.GRID_HEIGHT; j++) {
                double val = pheromones[i][j];
                if (val > 0.01) {
                    double rho = cachedPathSet.contains(i + "," + j) ? rhoConfirmed : rhoUnconfirmed;
                    pheromones[i][j] = val * (1 - rho);
                }
            }
        }
    }

    public synchronized void applyEliteReinforcement(List<Position> bestPath) {
        applyEliteReinforcement(bestPath, 1.0);
    }

    public synchronized void partialReset(List<Position> elitePath) {
        Set<String> pathSet = new HashSet<>();
        if (elitePath != null) {
            for (Position pos : elitePath) {
                pathSet.add(pos.x + "," + pos.y);
            }
        }

        for (int i = 0; i < Constants.GRID_WIDTH; i++) {
            for (int j = 0; j < Constants.GRID_HEIGHT; j++) {
                if (!pathSet.contains(i + "," + j)) {
                    pheromones[i][j] = 0.0;
                }
            }
        }
        System.out.println("[DIVERSIFICATION] Reinitialisation partielle des pheromones activee.");
    }

    public synchronized void applyEliteReinforcement(List<Position> bestPath, double factor) {
        if (bestPath == null || factor <= 0) {
            return;
        }
        double eliteAmount = 10.0 * Constants.ELITE_FACTOR * factor;
        for (Position pos : bestPath) {
            addPheromone(pos, eliteAmount);
        }
    }

    public synchronized double getPheromone(Position pos) {
        if (isValid(pos)) {
            return pheromones[pos.x][pos.y];
        }
        return 0.0;
    }

    public boolean isValid(Position pos) {
        return pos.x >= 0 && pos.x < Constants.GRID_WIDTH
            && pos.y >= 0 && pos.y < Constants.GRID_HEIGHT;
    }

    public List<Position> getValidNeighbors(Position pos) {
        List<Position> neighbors = new ArrayList<>();
        int[][] directions = {
            {-1, -1}, {-1, 0}, {-1, 1},
            {0, -1},           {0, 1},
            {1, -1},  {1, 0},  {1, 1}
        };

        for (int[] dir : directions) {
            Position newPos = new Position(pos.x + dir[0], pos.y + dir[1]);
            if (isValid(newPos)) {
                neighbors.add(newPos);
            }
        }

        return neighbors;
    }

    public Position getNestPosition() {
        return nestPosition;
    }

    public Position getFoodPosition() {
        return foodPosition;
    }

    public synchronized double[][] getPheromoneMap() {
        double[][] snapshot = new double[Constants.GRID_WIDTH][Constants.GRID_HEIGHT];
        for (int i = 0; i < Constants.GRID_WIDTH; i++) {
            System.arraycopy(pheromones[i], 0, snapshot[i], 0, Constants.GRID_HEIGHT);
        }
        return snapshot;
    }

    public void updateAntPosition(String antId, Position pos) {
        antPositions.put(antId, new Position(pos.x, pos.y));
    }

    public Map<String, Position> getAntPositions() {
        return new HashMap<>(antPositions);
    }

    public synchronized void setBestPath(List<Position> path) {
        this.bestPath = (path == null) ? new ArrayList<>() : new ArrayList<>(path);
    }

    public synchronized List<Position> getBestPath() {
        return new ArrayList<>(bestPath);
    }
}
