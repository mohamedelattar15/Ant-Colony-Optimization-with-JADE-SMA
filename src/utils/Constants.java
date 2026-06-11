// src/utils/Constants.java

package utils;

/**
 * Constantes par défaut de la simulation ACO.
 * Utilisées si aucune configuration personnalisée n'est fournie.
 * Pour une configuration dynamique, voir {@link SimulationConfig}.
 */
public class Constants {

    // Paramètres de l'environnement
    public static final int GRID_SIZE = 50;
    public static final int GRID_WIDTH = GRID_SIZE;
    public static final int GRID_HEIGHT = GRID_SIZE;

    // Paramètres des fourmis
    public static final int NUM_ANTS = 50;
    public static final double ALPHA = 1.0;
    public static final double BETA = 1.0;
    public static final double RHO = 0.02;
    public static final double RHO_CONFIRMED = 0.005;
    public static final double RHO_UNCONFIRMED = 0.04;

    // Paramètres stratégiques
    public static final int PERCEPTION_RADIUS = 3;
    public static final double ELITE_FACTOR = 0.5;
    public static final double RANDOM_EXPLORATION = 0.15;
    public static final double EXTRA_EXPLORATION_RATE = 0.20;
    public static final int EXPLORATION_BOOST_TICKS = 25;
    public static final int DIVERSIFICATION_BOOST_TICKS = 40;
    public static final double VISITED_PATH_PENALTY = 0.35;
    public static final double BACKTRACK_PENALTY = 0.15;
    public static final double PATH_SIMILARITY_THRESHOLD = 0.80;
    public static final double DISTANCE_TOLERANCE_RATIO = 0.05;
    public static final int RECRUITMENT_COOLDOWN = 80;

    // Positions fixes
    public static final int NEST_X = 5;
    public static final int NEST_Y = 5;
    public static final int FOOD_X = 45;
    public static final int FOOD_Y = 45;

    // Simulation
    public static final long TICK_TIME = 100;

    private Constants() {}
}
