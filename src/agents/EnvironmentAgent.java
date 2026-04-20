// src/agents/EnvironmentAgent.java

package agents;

import environment.Grid;
import environment.GridVisualization;
import environment.Position;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.lang.acl.ACLMessage;
import utils.Constants;
import utils.Statistics;

public class EnvironmentAgent extends Agent {

    private Grid grid;
    private GridVisualization visualization;
    private Statistics stats;
    private int iteration = 0;

    @Override
    protected void setup() {
        this.grid = new Grid();
        this.stats = new Statistics();

        System.out.println("=== Agent Environnement Cree ===");
        System.out.println("Fourmiliere: " + grid.getNestPosition());
        System.out.println("Nourriture: " + grid.getFoodPosition());

        createAnts();
        this.visualization = new GridVisualization(grid);

        addBehaviour(new EvaporationBehaviour(this, Constants.TICK_TIME * 2));
        addBehaviour(new RecruitmentListener());
    }

    private void createAnts() {
        for (int i = 0; i < Constants.NUM_ANTS; i++) {
            try {
                String antName = "Ant_" + i;
                jade.wrapper.AgentController ac = getContainerController().createNewAgent(
                    antName,
                    "agents.AntAgent",
                    new Object[] {grid, stats}
                );
                ac.start();
            } catch (Exception e) {
                System.out.println("Erreur creation fourmi: " + e.getMessage());
            }
        }
        System.out.println(Constants.NUM_ANTS + " fourmis creees");
    }

    private class RecruitmentListener extends CyclicBehaviour {
        private int lastReinforcementIteration = -Constants.RECRUITMENT_COOLDOWN;

        @Override
        public void action() {
            ACLMessage msg = receive();
            if (msg == null) {
                block();
                return;
            }

            String content = msg.getContent();
            if (content == null || !content.startsWith("FOOD_FOUND")) {
                return;
            }

            double factor = 0.3;
            String pathSignature = null;
            String[] parts = content.split(":");

            if (parts.length >= 2) {
                try {
                    factor = Double.parseDouble(parts[1]);
                } catch (NumberFormatException ignored) {
                    factor = 0.3;
                }
            }
            if (parts.length >= 3) {
                pathSignature = parts[2];
            }

            if (iteration - lastReinforcementIteration < Constants.RECRUITMENT_COOLDOWN) {
                sendFeedback(msg.getSender(), "PATH_REJECTED:COOLDOWN");
                return;
            }

            if (stats.getBestPath() != null && stats.matchesCurrentBest(pathSignature)) {
                lastReinforcementIteration = iteration;

                System.out.println(
                    "[COMM:RECV][FOOD_FOUND] L'Environnement accepte le recrutement de " +
                    msg.getSender().getLocalName() +
                    " (facteur: " + String.format("%.0f%%", factor * 100) + ")"
                );
                System.out.println(
                    "[RECRUTEMENT] Renforcement elite x" +
                    String.format("%.0f%%", factor * 100) +
                    " (confirmations: " + stats.getConfirmationCount() + "/" +
                    Statistics.FULL_THRESHOLD + ")"
                );

                grid.applyEliteReinforcement(stats.getBestPath(), factor);
                sendFeedback(
                    msg.getSender(),
                    "PATH_ACCEPTED:" + factor + ":" + stats.getConfirmationCount()
                );
            } else {
                System.out.println(
                    "[COMM:RECV][FOOD_FOUND] Rejet du recrutement de " +
                    msg.getSender().getLocalName() +
                    " (signature obsolete ou non confirmee)."
                );
                sendFeedback(msg.getSender(), "PATH_REJECTED:SIGNATURE");
            }
        }
    }

    private class EvaporationBehaviour extends TickerBehaviour {
        public EvaporationBehaviour(Agent a, long period) {
            super(a, period);
        }

        @Override
        protected void onTick() {
            stats.tick();

            grid.evaporateDifferentiated(stats.getBestPath(), stats.getConfirmationCount());

            if (stats.getBestPath() != null
                && stats.getConfirmationCount() >= Statistics.MEDIUM_THRESHOLD
                && iteration % 20 == 0) {

                double factor = stats.getConfirmationCount() >= Statistics.FULL_THRESHOLD ? 0.5 : 0.25;
                grid.applyEliteReinforcement(stats.getBestPath(), factor);
            }

            if (stats.isStagnating()) {
                System.out.println(
                    "\n[STAGNATION] Iteration " + iteration + " -> diversification activee."
                );
                grid.partialReset(stats.getBestPath());
                stats.resetStagnation();
                broadcastToAnts("DIVERSIFY");
            }

            visualization.refresh();
            iteration++;

            if (iteration % 50 == 0) {
                System.out.println("\n--- Rapport Environnement Iteration " + iteration + " ---");
                displayGridInfo();
                stats.printStats();
            }
        }
    }

    private void sendFeedback(AID receiver, String content) {
        ACLMessage feedback = new ACLMessage(ACLMessage.INFORM);
        feedback.addReceiver(receiver);
        feedback.setConversationId("ant-colony-feedback");
        feedback.setContent(content);
        send(feedback);
        System.out.println("[COMM:SEND][" + content.split(":")[0] + "] Environment -> " + receiver.getLocalName());
    }

    private void broadcastToAnts(String content) {
        ACLMessage broadcast = new ACLMessage(ACLMessage.INFORM);
        for (int i = 0; i < Constants.NUM_ANTS; i++) {
            broadcast.addReceiver(new AID("Ant_" + i, AID.ISLOCALNAME));
        }
        broadcast.setConversationId("ant-colony-broadcast");
        broadcast.setContent(content);
        send(broadcast);
        System.out.println("[COMM:SEND][" + content + "] Environment -> all ants");
    }

    private void displayGridInfo() {
        double maxPheromone = 0;
        for (int i = 0; i < Constants.GRID_WIDTH; i++) {
            for (int j = 0; j < Constants.GRID_HEIGHT; j++) {
                maxPheromone = Math.max(maxPheromone, grid.getPheromone(new Position(i, j)));
            }
        }
        System.out.println(String.format("Pheromone max: %.2f", maxPheromone));
    }
}
