// src/agents/AntAgent.java

package agents;

import environment.Grid;
import environment.Position;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utils.Constants;
import utils.SimulationRuntimeControl;
import utils.Statistics;

public class AntAgent extends Agent {

    private static final Logger log = LoggerFactory.getLogger(AntAgent.class);

    public static final String SERVICE_NAME = "AntService";

    private Position position;
    private List<Position> path;
    private Grid grid;
    private Statistics stats;
    private Position lastDirection;
    private boolean hasFood;
    private boolean hasRecruited;
    private double totalDistance;
    private boolean returning;
    private static int antCount = 0;
    private int antId;
    private int explorationBoostTicks;
    private int stepsSinceLastFood;
    private int stepsSinceLastReturn;
    private AID environmentAID;
    private final Random random = new Random();

    @Override
    protected void setup() {
        Object[] args = getArguments();
        this.grid = (Grid) args[0];
        this.stats = (Statistics) args[1];

        this.position = new Position(grid.getNestPosition().x, grid.getNestPosition().y);
        this.path = new ArrayList<>();
        this.path.add(position);
        this.hasFood = false;
        this.hasRecruited = false;
        this.totalDistance = 0;
        this.returning = false;
        this.antId = ++antCount;
        this.lastDirection = null;
        this.explorationBoostTicks = 0;
        this.stepsSinceLastFood = 0;
        this.stepsSinceLastReturn = 0;

        registerWithDF();
        this.environmentAID = lookupAgent(EnvironmentAgent.SERVICE_NAME);
        if (environmentAID == null) {
            log.warn("{}: EnvironmentAgent introuvable au démarrage", getLocalName());
        }

        grid.updateAntPosition(getLocalName(), position);
        log.debug("Fourmi #{} créée à {}", antId, position);

        addBehaviour(new AntMoveBehaviour(this, Constants.TICK_TIME));
        addBehaviour(new EnvironmentFeedbackListener());
    }

    private void registerWithDF() {
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType(SERVICE_NAME);
        sd.setName("Ant-" + antId);
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
        } catch (FIPAException e) {
            log.error("{}: Échec enregistrement DF", getLocalName(), e);
        }
    }

    private AID lookupAgent(String serviceName) {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType(serviceName);
        template.addServices(sd);
        try {
            DFAgentDescription[] result = DFService.search(this, template);
            if (result.length > 0) return result[0].getName();
        } catch (FIPAException e) {
            log.warn("{}: Recherche DF échouée pour {}", getLocalName(), serviceName);
        }
        return null;
    }

    private class AntMoveBehaviour extends TickerBehaviour {
        public AntMoveBehaviour(Agent a, long period) {
            super(a, period);
        }

        @Override
        protected void onTick() {
            if (SimulationRuntimeControl.isPaused()) return;
            if (explorationBoostTicks > 0) explorationBoostTicks--;

            stepsSinceLastFood++;
            stepsSinceLastReturn++;
            // ✅ CORRECTION : timeout d'exploration → retour forcé au nid
            if (!hasFood && stepsSinceLastFood > 2000) {
                log.debug("{}: Timeout exploration ({} pas), retour au nid", getLocalName(), stepsSinceLastFood);
                returning = true;
                stepsSinceLastFood = 0;
            }
            // Timeout de retour (sécurité anti-boucle)
            if (returning && stepsSinceLastReturn > 2000) {
                log.debug("{}: Timeout retour, reset", getLocalName());
                returning = false;
                hasFood = false;
                stepsSinceLastReturn = 0;
            }

            if (hasFood && !returning) returning = true;

            if (returning && position.equals(grid.getNestPosition())) {
                path.clear();
                path.add(position);
                hasFood = false;
                hasRecruited = false;
                returning = false;
                totalDistance = 0;
                lastDirection = null;
                stepsSinceLastFood = 0;
                stepsSinceLastReturn = 0;
                return;
            }

            moveAnt();

            if (position.equals(grid.getFoodPosition()) && !hasFood) {
                hasFood = true;
                returning = true;
                stepsSinceLastFood = 0;

                // ✅ CORRECTION : simplification du chemin avant dépôt
                List<Position> cleanedPath = simplifyPath(path);
                path.clear();
                path.addAll(cleanedPath);
                totalDistance = computePathDistance(cleanedPath);
                deposePheromones();

                Statistics.PathUpdate update = stats.recordAntPath(new ArrayList<>(path), totalDistance);
                double reinforceFactor = update.getReinforcementFactor();

                if (!hasRecruited && environmentAID != null) {
                    hasRecruited = true;
                    ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
                    msg.addReceiver(environmentAID);
                    msg.setConversationId("ant-colony-food");
                    msg.setContent("FOOD_FOUND:" + reinforceFactor + ":" + update.getBestPathSignature());

                    log.info("[SEND] {} -> Environment (renfort {}%, confirmations: {})",
                            getLocalName(), Math.round(reinforceFactor * 100), update.getConfirmationCount());
                    send(msg);
                }
            }
        }
    }

    private class EnvironmentFeedbackListener extends CyclicBehaviour {
        @Override
        public void action() {
            ACLMessage msg = receive();
            if (msg == null) { block(); return; }

            String content = msg.getContent();
            if (content == null) return;

            if (content.startsWith("PATH_ACCEPTED")) {
                log.debug("[RECV] {} chemin accepté", getLocalName());
            } else if (content.startsWith("PATH_REJECTED")) {
                explorationBoostTicks = Math.max(explorationBoostTicks, Constants.EXPLORATION_BOOST_TICKS);
                log.debug("[RECV] {} chemin rejeté, exploration boostée", getLocalName());
            } else if (content.startsWith("DIVERSIFY")) {
                explorationBoostTicks = Math.max(explorationBoostTicks, Constants.DIVERSIFICATION_BOOST_TICKS);
                log.debug("[RECV] {} diversification activée", getLocalName());
            }
        }
    }

    private void moveAnt() {
        Position nextPos;

        if (returning) {
            if (path.size() > 1) {
                nextPos = path.get(path.size() - 2);
                path.remove(path.size() - 1);
            } else {
                return;
            }
        } else {
            nextPos = chooseNextPosition();
        }

        if (nextPos != null) {
            double dist = position.distanceTo(nextPos);
            totalDistance += dist;
            lastDirection = new Position(nextPos.x - position.x, nextPos.y - position.y);
            position = nextPos;

            if (!returning) {
                path.add(new Position(position.x, position.y));
            }
            grid.updateAntPosition(getLocalName(), position);
        }
    }

    private Position chooseNextPosition() {
        List<Position> neighbors = grid.getValidNeighbors(position);
        if (neighbors.isEmpty()) return null;

        Position previousPosition = path.size() > 1 ? path.get(path.size() - 2) : null;
        List<Position> filteredNeighbors = new ArrayList<>(neighbors);
        if (previousPosition != null && filteredNeighbors.size() > 1) {
            filteredNeighbors.removeIf(neighbor -> neighbor.equals(previousPosition));
        }
        if (filteredNeighbors.isEmpty()) filteredNeighbors = neighbors;

        double explorationRate = SimulationRuntimeControl.getExplorationRate();
        if (random.nextDouble() < explorationRate) {
            return filteredNeighbors.get(random.nextInt(filteredNeighbors.size()));
        }

        double[] probabilities = new double[filteredNeighbors.size()];
        double sum = 0;

        for (int i = 0; i < filteredNeighbors.size(); i++) {
            Position neighbor = filteredNeighbors.get(i);
            double pheromone = grid.getPheromone(neighbor);

            double persistence = 1.0;
            if (lastDirection != null) {
                int dx = neighbor.x - position.x;
                int dy = neighbor.y - position.y;
                if (dx == lastDirection.x && dy == lastDirection.y) {
                    persistence = 3.0;
                }
            }

            double foodProximity = localFoodAttraction(neighbor);
            double visitPenalty = hasVisitedRecently(neighbor) ? Constants.VISITED_PATH_PENALTY : 1.0;
            double backtrackPenalty = neighbor.equals(previousPosition) ? Constants.BACKTRACK_PENALTY : 1.0;

            double alpha = SimulationRuntimeControl.getAlpha();
            double beta = SimulationRuntimeControl.getBeta();
            probabilities[i] = Math.pow(pheromone + 1.0, alpha)
                * Math.pow(foodProximity, beta)
                * persistence
                * visitPenalty
                * backtrackPenalty;
            sum += probabilities[i];
        }

        double r = random.nextDouble() * sum;
        double cumulative = 0;
        for (int i = 0; i < probabilities.length; i++) {
            cumulative += probabilities[i];
            if (r <= cumulative) return filteredNeighbors.get(i);
        }
        return filteredNeighbors.get(filteredNeighbors.size() - 1);
    }

    private double currentRandomExplorationRate() {
        double base = SimulationRuntimeControl.getExplorationRate();
        if (explorationBoostTicks > 0) {
            return Math.min(0.95, base + Constants.EXTRA_EXPLORATION_RATE);
        }
        return base;
    }

    private boolean hasVisitedRecently(Position candidate) {
        int start = Math.max(0, path.size() - 12);
        for (int i = start; i < path.size(); i++) {
            if (path.get(i).equals(candidate)) return true;
        }
        return false;
    }

    /** ✅ Heuristique : attraction vers la nourriture (gradient global) */
    private double localFoodAttraction(Position neighbor) {
        Position food = grid.getFoodPosition();
        Position current = position;

        // Distance actuelle à la nourriture
        int currentDist = Math.abs(current.x - food.x) + Math.abs(current.y - food.y);
        // Distance du voisin à la nourriture
        int neighborDist = Math.abs(neighbor.x - food.x) + Math.abs(neighbor.y - food.y);

        // Si le voisin est plus proche de la nourriture, forte attraction
        if (neighborDist < currentDist) {
            return 5.0 + (50.0 / (neighborDist + 1));
        }

        // Perception locale : bonus si très proche
        if (neighborDist <= Constants.PERCEPTION_RADIUS) return 8.0;

        // Sinon, attraction faible
        return 1.0 + (10.0 / (neighborDist + 1));
    }

    /** ✅ Dépôt des phéromones sur tout le chemin trouvé */
    private void deposePheromones() {
        double pheromoneAmount = 100.0 / (1.0 + totalDistance);
        for (Position pos : path) {
            grid.addPheromone(pos, pheromoneAmount);
        }
        log.info("Fourmi #{} a déposé des phéromones. Distance: {}", antId, String.format("%.2f", totalDistance));
    }

    /** ✅ Simplification du chemin (suppression des boucles) */
    private List<Position> simplifyPath(List<Position> rawPath) {
        List<Position> simple = new ArrayList<>();
        for (Position cell : rawPath) {
            int idx = simple.indexOf(cell);
            if (idx >= 0) {
                simple.subList(idx, simple.size()).clear();
            }
            simple.add(new Position(cell.x, cell.y));
        }
        return simple;
    }

    /** ✅ Calcul de distance totale d'un chemin */
    private double computePathDistance(List<Position> path) {
        double dist = 0;
        for (int i = 1; i < path.size(); i++) {
            dist += path.get(i - 1).distanceTo(path.get(i));
        }
        return dist;
    }

    @Override
    protected void takeDown() {
        try { DFService.deregister(this); } catch (FIPAException ignored) {}
        log.debug("Fourmi #{} supprimée", antId);
    }
}
