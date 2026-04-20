# Ant Colony SMA

Ce projet implemente une simulation de colonie de fourmis en Java avec JADE, dans une approche de Systeme Multi-Agents (SMA) inspiree de l'algorithme ACO (Ant Colony Optimization).

L'objectif est de faire cooperer plusieurs agents "fourmis" pour decouvrir puis renforcer progressivement un bon chemin entre une fourmiliere et une source de nourriture, sans connaissance globale de la grille.

## Objectif du projet

Le systeme cherche a reproduire trois mecanismes classiques d'une colonie de fourmis :

- exploration locale par plusieurs agents autonomes ;
- depot de pheromones sur les chemins interessants ;
- convergence collective vers un chemin plus court ou plus stable.

Le projet ajoute aussi une logique SMA :

- un agent environnement centralise la grille et les statistiques ;
- les fourmis communiquent avec l'environnement via des messages JADE ;
- l'environnement repond aux fourmis avec des retours explicites ;
- le renforcement du meilleur chemin depend de confirmations collectives.

## Technologies utilisees

- Java
- JADE (`lib/jade.jar`)
- Swing pour la visualisation de la grille

## Structure du projet

```text
AntColony_SMA/
|-- lib/
|   |-- jade.jar
|-- src/
|   |-- agents/
|   |   |-- AntAgent.java
|   |   `-- EnvironmentAgent.java
|   |-- environment/
|   |   |-- Grid.java
|   |   |-- GridVisualization.java
|   |   `-- Position.java
|   |-- main/
|   |   `-- LauncherMain.java
|   `-- utils/
|       |-- Constants.java
|       `-- Statistics.java
`-- bin/
```

## Description des fichiers principaux

### `src/main/LauncherMain.java`

Point d'entree du projet.

Responsabilites :

- demarrer la runtime JADE ;
- creer le conteneur principal ;
- lancer l'agent `Environment` ;
- lancer le `Sniffer` JADE par defaut ;
- permettre un lancement sans `Sniffer` avec `--no-sniffer`.

### `src/agents/EnvironmentAgent.java`

Agent central du systeme.

Responsabilites :

- creer la grille partagee ;
- creer et lancer les agents fourmis ;
- ecouter les messages `FOOD_FOUND` envoyes par les fourmis ;
- accepter ou rejeter les recrutements ;
- repondre aux fourmis avec `PATH_ACCEPTED`, `PATH_REJECTED` ou `DIVERSIFY` ;
- appliquer l'evaporation des pheromones ;
- appliquer le renforcement elite sur le meilleur chemin ;
- detecter la stagnation et declencher une diversification ;
- rafraichir l'interface graphique.

### `src/agents/AntAgent.java`

Agent representant une fourmi.

Responsabilites :

- explorer la grille case par case ;
- choisir une position suivante par un mouvement probabiliste ;
- memoriser le chemin parcouru ;
- deposer des pheromones quand la nourriture est trouvee ;
- retourner a la fourmiliere en suivant le chemin inverse ;
- envoyer un message `FOOD_FOUND` a l'environnement ;
- recevoir les retours de l'environnement et ajuster son niveau d'exploration.

### `src/environment/Grid.java`

Modele de la grille partagee.

Responsabilites :

- stocker le niveau de pheromones sur chaque case ;
- fournir les voisins valides ;
- appliquer le depot et l'evaporation ;
- proteger les acces a l'etat partage ;
- conserver les positions courantes des fourmis.

### `src/environment/GridVisualization.java`

Affichage graphique de la simulation avec Swing.

Responsabilites :

- dessiner la grille ;
- afficher les pheromones ;
- afficher la fourmiliere, la nourriture et les fourmis ;
- rafraichir regulierement la fenetre.

### `src/environment/Position.java`

Objet simple representant une coordonnee `(x, y)` sur la grille.

### `src/utils/Statistics.java`

Gestion de l'apprentissage collectif.

Responsabilites :

- memoriser le meilleur chemin trouve ;
- suivre sa distance ;
- compter les confirmations collectives ;
- detecter la stagnation ;
- retourner un facteur de renforcement progressif.

### `src/utils/Constants.java`

Contient tous les parametres de simulation :

- taille de grille ;
- nombre de fourmis ;
- coefficients ACO ;
- taux d'evaporation ;
- intensite du renforcement ;
- cooldown de recrutement ;
- penalites contre les boucles ;
- boost d'exploration apres rejet ou diversification.

## Fonctionnement global

Le cycle de simulation est le suivant :

1. l'environnement initialise la grille, la fourmiliere et la nourriture ;
2. plusieurs fourmis sont creees ;
3. chaque fourmi explore localement selon les pheromones, la direction precedente et une part d'aleatoire ;
4. quand une fourmi trouve la nourriture, elle depose des pheromones et enregistre son chemin ;
5. la fourmi envoie `FOOD_FOUND` a l'environnement ;
6. l'environnement valide ou rejette le recrutement ;
7. la fourmi recoit un retour direct de l'environnement ;
8. les pheromones s'evaporent a chaque cycle ;
9. si le systeme stagne trop longtemps, l'environnement diffuse `DIVERSIFY`.

## Communication entre agents

La communication JADE existe bien et elle est maintenant bidirectionnelle.

### Messages envoyes par les fourmis

- `FOOD_FOUND:factor:signature`

Ce message signale :

- qu'une fourmi a atteint la nourriture ;
- le facteur de renforcement propose ;
- la signature du meilleur chemin courant.

### Messages envoyes par l'environnement

- `PATH_ACCEPTED:factor:confirmations`
- `PATH_REJECTED:reason`
- `DIVERSIFY`

Effets :

- `PATH_ACCEPTED` confirme que le recrutement a ete pris en compte ;
- `PATH_REJECTED` relance davantage l'exploration locale ;
- `DIVERSIFY` augmente temporairement l'exploration apres stagnation.

## Logique ACO / SMA implementees

### 1. Exploration probabiliste

Le choix du prochain mouvement depend de plusieurs facteurs :

- le niveau de pheromones local ;
- la persistance de direction ;
- une attraction locale vers la nourriture ;
- une penalite sur les cases recemment visitees ;
- une penalite de retour arriere immediat ;
- une part d'exploration aleatoire ;
- un boost temporaire d'exploration si l'environnement rejette un recrutement.

### 2. Depot de pheromones

Quand une fourmi atteint la nourriture, elle depose une quantite de pheromones inversement proportionnelle a la distance parcourue :

```text
pheromone = 100 / (1 + distance)
```

Donc un chemin plus court depose en general un signal plus utile.

### 3. Validation collective

Le meilleur chemin n'est pas seulement choisi par la premiere fourmi qui trouve la nourriture.

Le systeme verifie aussi :

- la distance du chemin ;
- la similarite avec le meilleur chemin actuel ;
- le nombre de confirmations collectives.

Le renforcement progressif suit cette logique :

- `0.3` : premiere validation ;
- `0.6` : chemin confirme ;
- `1.0` : chemin fortement valide.

### 4. Evaporation differenciee

Les cases du meilleur chemin confirme s'evaporent plus lentement que les autres.

Cela permet :

- de conserver les bonnes routes plus longtemps ;
- de faire disparaitre plus vite le bruit d'exploration.

### 5. Diversification

Si aucune amelioration n'apparait pendant un certain nombre de cycles :

- les pheromones non elites sont reinitialisees ;
- l'environnement envoie `DIVERSIFY` a toutes les fourmis ;
- les fourmis augmentent temporairement leur exploration.

## Compilation

Depuis le dossier du projet :

```powershell
javac -cp "lib/jade.jar;src" -d bin src\utils\*.java src\environment\*.java src\agents\*.java src\main\*.java
```

## Execution

Lancement normal avec `Sniffer` :

```powershell
java -cp "lib/jade.jar;bin" main.LauncherMain
```

Lancement sans `Sniffer` :

```powershell
java -cp "lib/jade.jar;bin" main.LauncherMain --no-sniffer
```

## Resultat attendu

Lors de l'execution :

- une fenetre JADE s'ouvre ;
- une grille graphique s'affiche ;
- les fourmis explorent depuis la fourmiliere vers la nourriture ;
- les pheromones deviennent visibles sur les chemins visites ;
- les messages JADE sont observables dans le `Sniffer` ;
- un chemin dominant emerge progressivement.

## Remarques

- Le projet fonctionne surtout comme une simulation SMA centralisee dans un conteneur JADE unique.
- Le coeur actif du projet se trouve dans `agents/`, `environment/`, `utils/` et `main/`.
- Le `Sniffer` est conserve par defaut car il est utile pour observer la communication inter-agents.

## Ameliorations possibles

- ajouter des obstacles dans la grille ;
- serialiser les statistiques de simulation ;
- exporter des courbes de convergence ;
- comparer plusieurs jeux de parametres ACO ;
- ajouter des tests automatiques pour la logique de statistiques et de grille ;
- normaliser tous les fichiers en UTF-8 propre.
#   A n t - C o l o n y - O p t i m i z a t i o n - w i t h - J A D E - S M A  
 