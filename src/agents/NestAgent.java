// src/agents/NestAgent.java

package agents;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.wrapper.AgentController;
import jade.wrapper.StaleProxyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import environment.Grid;
import utils.SimulationConfig;
import utils.Statistics;

/**
 * Agent représentant le nid de la colonie.
 * Crée les fourmis et synchronise les retours.
 */
public class NestAgent extends Agent {

    private static final Logger log = LoggerFactory.getLogger(NestAgent.class);

    public static final String SERVICE_NAME = "NestService";
    public static final String ONTOLOGY_ANT_RETURNED = "ANT_RETURNED";
    public static final String ONTOLOGY_NEW_TRIP = "NEW_TRIP";

    private SimulationConfig config;
    private Grid grid;
    private Statistics stats;
    private int totalReturns = 0;

    @Override
    protected void setup() {
        Object[] args = getArguments();
        this.config = (args != null && args.length > 0 && args[0] instanceof SimulationConfig)
                ? (SimulationConfig) args[0]
                : SimulationConfig.defaults();
        // grid et stats sont passés en arguments supplémentaires
        if (args != null && args.length >= 3) {
            if (args[1] instanceof Grid) this.grid = (Grid) args[1];
            if (args[2] instanceof Statistics) this.stats = (Statistics) args[2];
        }

        registerWithDF();
        log.info("NestAgent prêt. Vais créer {} fourmis.", config.getAntCount());
        addBehaviour(new HandleReturnedAnts());
        addBehaviour(new SpawnAntsBehaviour());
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
        } catch (FIPAException e) {
            log.error("NestAgent: Échec enregistrement DF", e);
        }
    }

    private class HandleReturnedAnts extends CyclicBehaviour {
        private final MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                MessageTemplate.MatchOntology(ONTOLOGY_ANT_RETURNED));

        @Override
        public void action() {
            ACLMessage msg = myAgent.receive(mt);
            if (msg == null) { block(); return; }

            totalReturns++;
            log.debug("{} de retour au nid. Retours: {}", msg.getSender().getLocalName(), totalReturns);

            ACLMessage reply = msg.createReply();
            reply.setPerformative(ACLMessage.INFORM);
            reply.setOntology(ONTOLOGY_NEW_TRIP);
            reply.setContent("new_trip");
            myAgent.send(reply);
        }
    }

    private class SpawnAntsBehaviour extends OneShotBehaviour {
        @Override
        public void action() {
            for (int i = 0; i < config.getAntCount(); i++) {
                String antName = "Ant_" + i;
                try {
                    Object[] antArgs;
                    if (grid != null && stats != null) {
                        antArgs = new Object[]{grid, stats};
                    } else {
                        antArgs = new Object[]{myAgent.getArguments()[0]};
                    }
                    AgentController ant = myAgent.getContainerController()
                            .createNewAgent(antName, "agents.AntAgent", antArgs);
                    ant.start();
                } catch (StaleProxyException e) {
                    log.error("Échec création {}: {}", antName, e.getMessage());
                }
            }
            log.info("{} fourmis créées.", config.getAntCount());
        }
    }

    @Override
    protected void takeDown() {
        try { DFService.deregister(this); } catch (FIPAException ignored) {}
        log.info("NestAgent terminé. Retours totales: {}", totalReturns);
    }
}
