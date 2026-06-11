// src/agents/EnvironmentAgent.java

package agents;

import environment.Grid;
import environment.GridVisualization;
import environment.Position;
import environment.SimulationFrame;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import environment.SimulationFrame;
import utils.Constants;
import utils.SimulationConfig;
import utils.SimulationRuntimeControl;
import utils.Statistics;

public class EnvironmentAgent extends Agent {

    private static final Logger log = LoggerFactory.getLogger(EnvironmentAgent.class);

    public static final String SERVICE_NAME = "EnvironmentService";

    private Grid grid;
    private GridVisualization visualization;
    private SimulationFrame simFrame;
    private Statistics stats;
    private SimulationConfig config;
    private int iteration = 0;
    private int lastReinforcementIteration = -Constants.RECRUITMENT_COOLDOWN;

    @Override
    protected void setup() {
        Object[] args = getArguments();
        this.config = (args != null && args.length > 0 && args[0] instanceof SimulationConfig)
                ? (SimulationConfig) args[0]
                : SimulationConfig.defaults();

        this.grid = new Grid();
        this.stats = new Statistics();
        SimulationRuntimeControl.initialize(config);

        registerWithDF();

        log.info("=== Agent Environnement Créé ===");
        log.info("Fourmilière: {} | Nourriture: {} | Grille: {}x{}",
                grid.getNestPosition(), grid.getFoodPosition(),
                config.getGridWidth(), config.getGridHeight());

        createAnts();
        this.visualization = new GridVisualization(grid);
        javax.swing.SwingUtilities.invokeLater(() -> {
            this.simFrame = new SimulationFrame(grid);
        });

        addBehaviour(new EvaporationBehaviour(this, config.getTickTime() * 2));
        addBehaviour(new RecruitmentListener());
    }

    private void registerWithDF() {
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType(SERVICE_NAME);
        sd.setName(SERVICE_NAME);
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
            log.info("EnvironmentAgent enregistré avec DF");
        } catch (FIPAException e) {
            log.error("Échec enregistrement DF", e);
        }
    }

    private void createAnts() {
        for (int i = 0; i < config.getAntCount(); i++) {
            try {
                String antName = "Ant_" + i;
                getContainerController().createNewAgent(
                    antName,
                    "agents.AntAgent",
                    new Object[] {grid, stats}
                ).start();
            } catch (Exception e) {
                log.error("Erreur création fourmi {}: {}", i, e.getMessage());
            }
        }
        log.info("{} fourmis créées", config.getAntCount());
    }

    private class RecruitmentListener extends CyclicBehaviour {
        @Override
        public void action() {
            ACLMessage msg = receive();
            if (msg == null) { block(); return; }

            String content = msg.getContent();
            if (content == null || !content.startsWith("FOOD_FOUND")) return;

            double factor = 0.3;
            String pathSignature = null;
            String[] parts = content.split(":");
            if (parts.length >= 2) {
                try { factor = Double.parseDouble(parts[1]); } catch (NumberFormatException ignored) {}
            }
            if (parts.length >= 3) pathSignature = parts[2];

            if (iteration - lastReinforcementIteration < config.getRecruitmentCooldown()) {
                sendFeedback(msg.getSender(), "PATH_REJECTED:COOLDOWN");
                return;
            }

            // ✅ Validation par signature
            if (stats.getBestPath() != null && stats.matchesCurrentBest(pathSignature)) {
                lastReinforcementIteration = iteration;

                log.info("[RECRUTEMENT] Renforcement élite x{}% (confirmations: {}/{})",
                        Math.round(factor * 100), stats.getConfirmationCount(), Statistics.FULL_THRESHOLD);

                grid.applyEliteReinforcement(stats.getBestPath(), factor);
                // ✅ Mettre à jour le meilleur chemin dans la grille pour l'affichage
                grid.setBestPath(stats.getBestPath());
                if (simFrame != null) {
                    simFrame.onBestPathFound(stats.getBestPath().size() - 1);
                }
                sendFeedback(msg.getSender(), "PATH_ACCEPTED:" + factor + ":" + stats.getConfirmationCount());
            } else {
                log.debug("Rejet du recrutement de {} (signature obsolète)", msg.getSender().getLocalName());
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
            if (SimulationRuntimeControl.isPaused()) return;
            stats.tick();
            grid.evaporateDifferentiated(stats.getBestPath(), stats.getConfirmationCount());

            if (stats.getBestPath() != null
                    && stats.getConfirmationCount() >= Statistics.MEDIUM_THRESHOLD
                    && iteration % 20 == 0) {

                double factor = stats.getConfirmationCount() >= Statistics.FULL_THRESHOLD ? 0.5 : 0.25;
                grid.applyEliteReinforcement(stats.getBestPath(), factor);
            }

            if (stats.isStagnating()) {
                log.warn("[STAGNATION] Itération {} → diversification activée", iteration);
                grid.partialReset(stats.getBestPath());
                stats.resetStagnation();
                broadcastToAnts("DIVERSIFY");
            }

            if (visualization != null) visualization.refresh();
            iteration++;

            if (iteration % 50 == 0) {
                log.info("--- Rapport Itération {} ---", iteration);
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
        log.debug("[SEND] {} -> {}", content.split(":")[0], receiver.getLocalName());
    }

    private void broadcastToAnts(String content) {
        ACLMessage broadcast = new ACLMessage(ACLMessage.INFORM);
        for (int i = 0; i < config.getAntCount(); i++) {
            broadcast.addReceiver(new AID("Ant_" + i, AID.ISLOCALNAME));
        }
        broadcast.setConversationId("ant-colony-broadcast");
        broadcast.setContent(content);
        send(broadcast);
        log.info("[BROADCAST] {} → toutes les fourmis", content);
    }

    @Override
    protected void takeDown() {
        if (simFrame != null) {
            javax.swing.SwingUtilities.invokeLater(() -> simFrame.shutdown());
        }
        try { DFService.deregister(this); } catch (FIPAException ignored) {}
        log.info("EnvironmentAgent terminé");
    }
}
