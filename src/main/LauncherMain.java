// src/main/LauncherMain.java

package main;

import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;

public class LauncherMain {

    public static void main(String[] args) {
        try {
            boolean enableSniffer = shouldEnableSniffer(args);

            System.out.println("========================================");
            System.out.println("  Systeme Multi-Agents : Colonie Fourmis");
            System.out.println("========================================\n");

            Runtime rt = Runtime.instance();

            Profile p = new ProfileImpl();
            p.setParameter("gui", "true");

            ContainerController mainContainer = rt.createMainContainer(p);

            System.out.println("Creation de l'agent Environnement...");
            AgentController environmentAgent = mainContainer.createNewAgent(
                "Environment",
                "agents.EnvironmentAgent",
                null
            );
            environmentAgent.start();

            if (enableSniffer) {
                System.out.println("Lancement du Sniffer JADE...");
                AgentController sniffer = mainContainer.createNewAgent(
                    "sniffer",
                    "jade.tools.sniffer.Sniffer",
                    new Object[] {"Environment;Ant*"}
                );
                sniffer.start();
            } else {
                System.out.println("Sniffer JADE desactive (--no-sniffer).");
            }

            System.out.println("Simulation lancee ! Consultez la fenetre JADE");
            System.out.println("Duree de simulation : ~100 secondes");

        } catch (Exception e) {
            System.out.println("Erreur lors du lancement:");
            e.printStackTrace();
        }
    }

    private static boolean shouldEnableSniffer(String[] args) {
        if (args == null) {
            return true;
        }

        for (String arg : args) {
            if ("--no-sniffer".equalsIgnoreCase(arg)) {
                return false;
            }
        }
        return true;
    }
}
