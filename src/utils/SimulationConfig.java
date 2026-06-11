package utils;

import java.io.Serializable;

/**
 * Configuration mutable de la simulation, partagée entre les agents.
 * Les valeurs peuvent être modifiées via l'interface utilisateur en temps réel.
 */
public class SimulationConfig implements Serializable {

    // Grille
    private int gridWidth = 50;
    private int gridHeight = 50;

    // Positions
    private int nestX = 5;
    private int nestY = 5;
    private int foodX = 45;
    private int foodY = 45;

    // Fourmis
    private int antCount = 50;

    // Paramètres ACO
    private double alpha = 1.0;
    private double beta = 1.0;
    private double rho = 0.02;
    private double rhoConfirmed = 0.005;
    private double rhoUnconfirmed = 0.04;
    private double eliteFactor = 0.5;
    private double randomExploration = 0.15;
    private double extraExplorationRate = 0.20;
    private int explorationBoostTicks = 25;
    private int diversificationBoostTicks = 40;
    private double visitedPathPenalty = 0.35;
    private double backtrackPenalty = 0.15;
    private double pathSimilarityThreshold = 0.80;
    private double distanceToleranceRatio = 0.05;
    private int recruitmentCooldown = 80;
    private int perceptionRadius = 3;
    private int stagnationThreshold = 300;
    private int mediumThreshold = 2;
    private int fullThreshold = 3;

    // Simulation
    private long tickTime = 100;
    private int antStepIntervalMs = 100;
    private int idleDelayMs = 500;

    public static SimulationConfig defaults() {
        return new SimulationConfig();
    }

    // --- Getters ---
    public int getGridWidth() { return gridWidth; }
    public int getGridHeight() { return gridHeight; }
    public int getNestX() { return nestX; }
    public int getNestY() { return nestY; }
    public int getFoodX() { return foodX; }
    public int getFoodY() { return foodY; }
    public int getAntCount() { return antCount; }
    public double getAlpha() { return alpha; }
    public double getBeta() { return beta; }
    public double getRho() { return rho; }
    public double getRhoConfirmed() { return rhoConfirmed; }
    public double getRhoUnconfirmed() { return rhoUnconfirmed; }
    public double getEliteFactor() { return eliteFactor; }
    public double getRandomExploration() { return randomExploration; }
    public double getExtraExplorationRate() { return extraExplorationRate; }
    public int getExplorationBoostTicks() { return explorationBoostTicks; }
    public int getDiversificationBoostTicks() { return diversificationBoostTicks; }
    public double getVisitedPathPenalty() { return visitedPathPenalty; }
    public double getBacktrackPenalty() { return backtrackPenalty; }
    public double getPathSimilarityThreshold() { return pathSimilarityThreshold; }
    public double getDistanceToleranceRatio() { return distanceToleranceRatio; }
    public int getRecruitmentCooldown() { return recruitmentCooldown; }
    public int getPerceptionRadius() { return perceptionRadius; }
    public int getStagnationThreshold() { return stagnationThreshold; }
    public int getMediumThreshold() { return mediumThreshold; }
    public int getFullThreshold() { return fullThreshold; }
    public long getTickTime() { return tickTime; }
    public int getAntStepIntervalMs() { return antStepIntervalMs; }
    public int getIdleDelayMs() { return idleDelayMs; }

    // --- Setters (avec clamping) ---
    public void setAlpha(double v) { this.alpha = clamp(v, 0.0, 5.0); }
    public void setBeta(double v) { this.beta = clamp(v, 0.0, 10.0); }
    public void setRandomExploration(double v) { this.randomExploration = clamp(v, 0.0, 1.0); }
    public void setRho(double v) { this.rho = clamp(v, 0.001, 0.5); }
    public void setAntStepIntervalMs(int v) { this.antStepIntervalMs = Math.max(20, v); }
    public void setAntCount(int v) { this.antCount = Math.max(1, v); }

    private double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public String toString() {
        return String.format("Config[grid=%dx%d, ants=%d, alpha=%.1f, beta=%.1f, rho=%.3f, explore=%.2f]",
                gridWidth, gridHeight, antCount, alpha, beta, rho, randomExploration);
    }
}
