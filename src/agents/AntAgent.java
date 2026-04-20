// src/agents/AntAgent.java

package agents;

import environment.Grid;
import environment.Position;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.lang.acl.ACLMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import utils.Constants;
import utils.Statistics;

public class AntAgent extends Agent {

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

        grid.updateAntPosition(getLocalName(), position);
        System.out.println("Fourmi #" + antId + " creee a " + position);

        addBehaviour(new AntMoveBehaviour(this, Constants.TICK_TIME));
        addBehaviour(new EnvironmentFeedbackListener());
    }

    private class AntMoveBehaviour extends TickerBehaviour {
        public AntMoveBehaviour(Agent a, long period) {
            super(a, period);
        }

        @Override
        protected void onTick() {
            if (explorationBoostTicks > 0) {
                explorationBoostTicks--;
            }

            if (hasFood && !returning) {
                returning = true;
            }

            if (returning && position.equals(grid.getNestPosition())) {
                path.clear();
                path.add(position);
                hasFood = false;
                hasRecruited = false;
                returning = false;
                totalDistance = 0;
                lastDirection = null;
            }

            moveAnt();

            if (position.equals(grid.getFoodPosition()) && !hasFood) {
                hasFood = true;
                returning = true;
                deposePheromones();

                Statistics.PathUpdate update = stats.recordAntPath(new ArrayList<>(path), totalDistance);
                double reinforceFactor = update.getReinforcementFactor();

                if (!hasRecruited) {
                    hasRecruited = true;
                    ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
                    msg.addReceiver(new AID("Environment", AID.ISLOCALNAME));
                    msg.setConversationId("ant-colony-food");
                    msg.setContent("FOOD_FOUND:" + reinforceFactor + ":" + update.getBestPathSignature());

                    System.out.println(
                        "[COMM:SEND][FOOD_FOUND] " + getLocalName() +
                        " -> Environment (renfort " +
                        String.format("%.0f%%", reinforceFactor * 100) +
                        ", confirmations: " + update.getConfirmationCount() + ")"
                    );
                    send(msg);
                }
            }
        }
    }

    private class EnvironmentFeedbackListener extends CyclicBehaviour {
        @Override
        public void action() {
            ACLMessage msg = receive();
            if (msg == null) {
                block();
                return;
            }

            String content = msg.getContent();
            if (content == null) {
                return;
            }

            if (content.startsWith("PATH_ACCEPTED")) {
                System.out.println("[COMM:RECV][PATH_ACCEPTED] " + getLocalName() + " recoit " + content);
            } else if (content.startsWith("PATH_REJECTED")) {
                explorationBoostTicks = Math.max(explorationBoostTicks, Constants.EXPLORATION_BOOST_TICKS);
                System.out.println("[COMM:RECV][PATH_REJECTED] " + getLocalName() + " relance l'exploration.");
            } else if (content.startsWith("DIVERSIFY")) {
                explorationBoostTicks = Math.max(explorationBoostTicks, Constants.DIVERSIFICATION_BOOST_TICKS);
                System.out.println("[COMM:RECV][DIVERSIFY] " + getLocalName() + " augmente son exploration.");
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
        if (neighbors.isEmpty()) {
            return null;
        }

        Position previousPosition = path.size() > 1 ? path.get(path.size() - 2) : null;
        List<Position> filteredNeighbors = new ArrayList<>(neighbors);
        if (previousPosition != null && filteredNeighbors.size() > 1) {
            filteredNeighbors.removeIf(neighbor -> neighbor.equals(previousPosition));
        }
        if (filteredNeighbors.isEmpty()) {
            filteredNeighbors = neighbors;
        }

        if (random.nextDouble() < currentRandomExplorationRate()) {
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

            probabilities[i] = Math.pow(pheromone + 1.0, Constants.ALPHA)
                * Math.pow(foodProximity, Constants.BETA)
                * persistence
                * visitPenalty
                * backtrackPenalty;
            sum += probabilities[i];
        }

        double r = random.nextDouble() * sum;
        double cumulative = 0;

        for (int i = 0; i < probabilities.length; i++) {
            cumulative += probabilities[i];
            if (r <= cumulative) {
                return filteredNeighbors.get(i);
            }
        }

        return filteredNeighbors.get(filteredNeighbors.size() - 1);
    }

    private double currentRandomExplorationRate() {
        if (explorationBoostTicks > 0) {
            return Math.min(0.95, Constants.RANDOM_EXPLORATION + Constants.EXTRA_EXPLORATION_RATE);
        }
        return Constants.RANDOM_EXPLORATION;
    }

    private boolean hasVisitedRecently(Position candidate) {
        int start = Math.max(0, path.size() - 12);
        for (int i = start; i < path.size(); i++) {
            if (path.get(i).equals(candidate)) {
                return true;
            }
        }
        return false;
    }

    private double localFoodAttraction(Position neighbor) {
        Position food = grid.getFoodPosition();
        if (neighbor.equals(food)) {
            return 100.0;
        }

        int dx = Math.abs(neighbor.x - food.x);
        int dy = Math.abs(neighbor.y - food.y);
        int chebyshevDistance = Math.max(dx, dy);
        if (chebyshevDistance <= Constants.PERCEPTION_RADIUS) {
            return 8.0;
        }

        return 1.0;
    }

    private void deposePheromones() {
        double pheromoneAmount = 100.0 / (1.0 + totalDistance);

        for (Position pos : path) {
            grid.addPheromone(pos, pheromoneAmount);
        }

        System.out.println(
            "Fourmi #" + antId + " a depose des pheromones. Distance: " +
            String.format("%.2f", totalDistance)
        );
    }

    @Override
    protected void takeDown() {
        System.out.println("Fourmi #" + antId + " supprimee");
    }
}
