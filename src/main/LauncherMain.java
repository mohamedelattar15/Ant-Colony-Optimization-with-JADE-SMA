// src/main/LauncherMain.java

package main;

import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utils.SimulationConfig;

public class LauncherMain {

    private static final Logger log = LoggerFactory.getLogger(LauncherMain.class);

    public static void main(String[] args) {
        try {
            boolean enableSniffer = shouldEnableSniffer(args);
            SimulationConfig config = SimulationConfig.defaults();

            log.info("========================================");
            log.info("  Système Multi-Agents : Colonie Fourmis (v2)");
            log.info("========================================");
            log.info("Configuration: {}", config);

            Runtime rt = Runtime.instance();
            rt.setCloseVM(true);

            Profile p = new ProfileImpl();
            p.setParameter("gui", "true");

            ContainerController mainContainer = rt.createMainContainer(p);

            log.info("Création des agents...");

            // 1. EnvironmentAgent (grille, phéromones, évaporation)
            mainContainer.createNewAgent(
                "Environment",
                "agents.EnvironmentAgent",
                new Object[] {config}
            ).start();

            Thread.sleep(300); // Attendre que Environment soit prêt

            // 2. FoodAgent (source de nourriture)
            mainContainer.createNewAgent(
                "Food",
                "agents.FoodAgent",
                new Object[] {config}
            ).start();

            // 3. NestAgent (création des fourmis)
            mainContainer.createNewAgent(
                "Nest",
                "agents.NestAgent",
                new Object[] {config}
            ).start();

            if (enableSniffer) {
                log.info("Lancement du Sniffer JADE...");
                mainContainer.createNewAgent(
                    "sniffer",
                    "jade.tools.sniffer.Sniffer",
                    new Object[] {"Environment;Food;Nest;Ant*"}
                ).start();
            } else {
                log.info("Sniffer JADE désactivé (--no-sniffer).");
            }

            log.info("Simulation lancée !");

        } catch (Exception e) {
            log.error("Erreur lors du lancement:", e);
        }
    }

    private static boolean shouldEnableSniffer(String[] args) {
        if (args == null) return true;
        for (String arg : args) {
            if ("--no-sniffer".equalsIgnoreCase(arg)) return false;
        }
        return true;
    }
}
