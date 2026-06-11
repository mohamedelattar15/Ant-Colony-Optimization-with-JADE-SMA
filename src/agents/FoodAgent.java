// src/agents/FoodAgent.java

package agents;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Agent représentant la source de nourriture.
 * Reçoit les notifications d'arrivée des fourmis et accuse réception.
 */
public class FoodAgent extends Agent {

    private static final Logger log = LoggerFactory.getLogger(FoodAgent.class);

    public static final String SERVICE_NAME = "FoodService";
    public static final String ONTOLOGY_ANT_ARRIVED = "ANT_ARRIVED";
    public static final String ONTOLOGY_FOOD_FOUND = "FOOD_FOUND";

    private int totalArrivals = 0;

    @Override
    protected void setup() {
        registerWithDF();
        log.info("FoodAgent prêt à la position nourriture");
        addBehaviour(new HandleAntArrivals());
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
            log.error("FoodAgent: Échec enregistrement DF", e);
        }
    }

    private class HandleAntArrivals extends CyclicBehaviour {
        private final MessageTemplate mt = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                MessageTemplate.MatchOntology(ONTOLOGY_ANT_ARRIVED));

        @Override
        public void action() {
            ACLMessage msg = myAgent.receive(mt);
            if (msg == null) { block(); return; }

            totalArrivals++;
            log.debug("Fourmi {} a atteint la nourriture. Total: {}", msg.getSender().getLocalName(), totalArrivals);

            ACLMessage reply = msg.createReply();
            reply.setPerformative(ACLMessage.INFORM);
            reply.setOntology(ONTOLOGY_FOOD_FOUND);
            reply.setContent("food_found");
            myAgent.send(reply);
        }
    }

    @Override
    protected void takeDown() {
        try { DFService.deregister(this); } catch (FIPAException ignored) {}
        log.info("FoodAgent terminé. Arrivées totales: {}", totalArrivals);
    }
}
