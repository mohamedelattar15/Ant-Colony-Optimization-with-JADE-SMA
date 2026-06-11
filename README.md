# 🐜 Ant Colony Optimization with JADE (SMA)

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=java&logoColor=white)
![JADE](https://img.shields.io/badge/Framework-JADE%204.6-blue?style=for-the-badge)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?style=for-the-badge&logo=apachemaven)
![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)

Une implémentation experte d'une colonie de fourmis utilisant les **Systèmes Multi-Agents (SMA)** et l'algorithme **ACO (Ant Colony Optimization)** sur la plateforme JADE. Architecture 4 agents avec GUI interactive, logs structurés SLF4J et découverte FIPA via DF Service.

---

## 📋 Table des Matières

- [🎯 Aperçu](#-aperçu-du-projet)
- [🏗️ Architecture](#️-architecture-du-projet)
- [🧠 Algorithme ACO](#-algorithme-aco)
- [🤖 Agents](#-agents)
- [📡 Communication](#-communication)
- [🖥️ Interface Utilisateur](#️-interface-utilisateur)
- [🚀 Installation](#-installation)
- [📊 Résultats](#-résultats)
- [📁 Structure du Projet](#-structure-du-projet)
- [📚 Documentation](#-documentation)
- [🎓 Valeur Pédagogique](#-valeur-pédagogique)

---

## 🎯 Aperçu du Projet

Ce projet simule le comportement émergent d'une colonie de fourmis. Chaque fourmi est un **agent autonome** qui explore son environnement, découvre des ressources et communique via **stigmergie** (phéromones) et messages ACL pour optimiser le chemin entre le nid et la nourriture.

### 🌟 Points Forts

| Fonctionnalité | Description |
|---|---|
| **🧠 Intelligence Distribuée** | Pas de contrôle central, le chemin émerge des interactions locales |
| **✅ Validation Collective** | Un chemin n'est renforcé qu'après confirmation par plusieurs agents |
| **🔄 Adaptation Dynamique** | Détection de stagnation + diversification automatique |
| **🎛️ Contrôle Temps Réel** | Pause, vitesse, alpha, beta, évaporation ajustables en direct |
| **📊 GUI Interactive** | Heatmap phéromones, meilleur chemin en bleu, métriques temps réel |
| **📡 Communication FIPA** | DF Service, ontologies, messages ACL structurés |

---

## 🏗️ Architecture du Projet

```
AntColony_SMA/
├── 📂 src/
│   ├── 📂 agents/           # Agents JADE (Ant, Environment, Food, Nest)
│   ├── 📂 environment/      # Grille, positions, GUI (GridPanel, SimulationFrame)
│   ├── 📂 main/             # Point d'entrée (LauncherMain)
│   ├── 📂 utils/            # Configuration, contrôle runtime, statistiques
│   └── 📂 main/resources/   # Configuration Logback
├── 📂 design/               # Documentation de conception
│   ├── 📂 GAIA/             # Modèle rôles et interactions
│   └── 📂 AUML/             # Diagrammes d'états et séquence
├── 📂 report/               # Rapport LaTeX
├── 📂 lib/                  # Dépendances (jade.jar, slf4j, logback)
├── 📄 pom.xml               # Build Maven
└── 📄 README.md
```

---

## 🧠 Algorithme ACO

### Règle de Transition Probabiliste

$$P_{ij}^k = \frac{[\tau_{ij}]^{\alpha} \cdot [\eta_{ij}]^{\beta} \cdot \psi_{ij} \cdot \pi_{ij}}{\sum_{l \in N_i^k} [\tau_{il}]^{\alpha} \cdot [\eta_{il}]^{\beta} \cdot \psi_{il} \cdot \pi_{il}}$$

| Symbole | Signification | Valeur par défaut |
|---|---|---|
| $\tau_{ij}$ | Intensité de phéromone | Dynamique |
| $\eta_{ij}$ | Attraction heuristique (gradient Manhattan) | $1 + \frac{50}{dist+1}$ |
| $\psi_{ij}$ | Persistance de direction | 3.0 (tout droit) ou 1.0 |
| $\pi_{ij}$ | Pénalité de visite récente | 0.35 ou 1.0 |
| $\alpha$ | Poids des phéromones | 1.0 (réglable) |
| $\beta$ | Poids de l'heuristique | 1.0 (réglable) |

### Évaporation Différenciée

$$\tau_{ij} \leftarrow \tau_{ij} \cdot (1 - \rho_{type})$$

- **Chemins confirmés** : $\rho_{confirmé} = 0.25 \times \rho_{base}$ (protection)
- **Reste de la grille** : $\rho_{bruit} = 2 \times \rho_{base}$ (nettoyage rapide)

### Validation Collective

| Seuil | Confirmations | Facteur de renforcement |
|---|---|---|
| Faible | 1 | 30% |
| **MEDIUM** | **2** | **60%** |
| **FULL** | **3** | **100%** |

### Anti-stagnation
- Détection après **300 cycles** sans amélioration
- Reset partiel des phéromones (préserve le meilleur chemin)
- Boost d'exploration pour toutes les fourmis (`DIVERSIFY`)

---

## 🤖 Agents

| Agent | Rôle | Comportements |
|---|---|---|
| **AntAgent** (×50) | Explore, trouve nourriture, dépose phéromones | `AntMoveBehaviour` (Ticker), `EnvironmentFeedbackListener` (Cyclic) |
| **EnvironmentAgent** | Grille, phéromones, évaporation, validation | `EvaporationBehaviour` (Ticker), `RecruitmentListener` (Cyclic) |
| **FoodAgent** | Source de nourriture, accusé réception | `HandleAntArrivals` (Cyclic) |
| **NestAgent** | Création des fourmis, synchronisation retours | `SpawnAntsBehaviour` (OneShot), `HandleReturnedAnts` (Cyclic) |

### Cycle de vie d'une fourmi

```
[EXPLORING] ──(nourriture trouvée)──> [FOUND_FOOD] ──(dépôt phéromones)──> [RETURNING] ──(arrivée nid)──> [IDLE] ──(pause)──> [EXPLORING]
     │                                                                                                              │
     └──(timeout 2000 pas)──> [RETURNING] (sans nourriture) ──────────────────────────────────────────────────────────┘
```

---

## 📡 Communication

### Messages ACL

| Message | Expéditeur | Destinataire | Ontologie | Contenu |
|---|---|---|---|---|
| `FOOD_FOUND` | AntAgent | EnvironmentAgent | — | `factor:pathSignature` |
| `PATH_ACCEPTED` | EnvironmentAgent | AntAgent | — | `factor:confirmations` |
| `PATH_REJECTED` | EnvironmentAgent | AntAgent | — | `raison` |
| `DIVERSIFY` | EnvironmentAgent | Toutes fourmis | — | (broadcast) |
| `ANT_ARRIVED` | AntAgent | FoodAgent | `ANT_ARRIVED` | position |
| `FOOD_FOUND` (reply) | FoodAgent | AntAgent | `FOOD_FOUND` | `food_found` |
| `ANT_RETURNED` | AntAgent | NestAgent | `ANT_RETURNED` | position |
| `NEW_TRIP` (reply) | NestAgent | AntAgent | `NEW_TRIP` | `new_trip` |

### Découverte d'agents (DF Service)

Tous les agents s'enregistrent dans le **Directory Facilitator** de JADE et se découvrent via le nom de service :

| Agent | Service Name |
|---|---|
| EnvironmentAgent | `EnvironmentService` |
| FoodAgent | `FoodService` |
| NestAgent | `NestService` |
| AntAgent | `AntService` |

---

## 🖥️ Interface Utilisateur

### GUI Interactive (`SimulationFrame`)

```
┌──────────────────────────────────────┬──────────────────────────┐
│                                      │  📊 Métriques           │
│                                      │  ┌────────────────────┐ │
│                                      │  │ Fourmis: 50        │ │
│          HEATMAP GRILLE              │  │ Phéromones max: X  │ │
│          (50×50)                     │  │ Meilleur chemin: Y │ │
│                                      │  └────────────────────┘ │
│    ● = Fourmi (noire)                │  🎛 Contrôles          │
│    █ = Nid (bleu "N")                │  ┌────────────────────┐ │
│    █ = Nourriture (rouge "F")        │  │ [⏸ Pause] [Reset] │ │
│    ═══ = Meilleur chemin (bleu)      │  │ Vitesse: ──●────   │ │
│    🟨🟧 = Phéromones (heatmap)       │  │ Explor.: ──●────   │ │
│                                      │  │ Alpha:   ──●────   │ │
│                                      │  │ Beta:    ──●────   │ │
│                                      │  │ Évap.:   ──●────   │ │
│                                      │  └────────────────────┘ │
│                                      │  📝 Événements          │
│                                      │  ┌────────────────────┐ │
│                                      │  │ > Nourriture       │ │
│                                      │  │ > Nouveau chemin   │ │
│                                      │  └────────────────────┘ │
└──────────────────────────────────────┴──────────────────────────┘
```

### Fenêtre JADE RMA
La plateforme JADE s'ouvre avec le **Sniffer** pour visualiser tous les échanges ACL entre agents.

---

## 🚀 Installation

### Prérequis
- **Java 17+** ([Télécharger](https://adoptium.net/temurin/releases/?version=17))
- **Maven 3.8+** ([Télécharger](https://maven.apache.org/download.cgi))

## 🚀 How to Run

### Prérequis
- **Java 17+** installé ([Télécharger](https://adoptium.net/temurin/releases/?version=17))
- **Maven 3.8+** installé ([Télécharger](https://maven.apache.org/download.cgi))

### 1️⃣ Avec Maven (recommandé)

```powershell
# Se placer dans le dossier du projet
cd "Ant-Colony-Optimization-with-JADE-SMA"

# Compiler
mvn clean compile

# Exécuter la simulation
mvn exec:java

# Ou tout en une commande
mvn clean compile exec:java
```

### 2️⃣ Sans Maven (compilation manuelle)

```powershell
cd "Ant-Colony-Optimization-with-JADE-SMA"

# Compiler
javac --release 17 -cp "lib/jade.jar;lib/slf4j-api-2.0.12.jar;lib/logback-classic-1.5.3.jar;lib/logback-core-1.5.3.jar" -d target/classes src/utils/*.java src/environment/*.java src/agents/*.java src/main/*.java

# Exécuter
java -cp "lib/jade.jar;lib/slf4j-api-2.0.12.jar;lib/logback-classic-1.5.3.jar;lib/logback-core-1.5.3.jar;target/classes" main.LauncherMain
```

### 3️⃣ Générer un JAR exécutable

```powershell
mvn clean package -DskipTests
java -jar target/ant-colony-aco-2.0.0-jar-with-dependencies.jar
```

### Options
- `--no-sniffer` : Désactive le Sniffer JADE (réduit la charge CPU)
  ```powershell
  mvn exec:java -Dexec.args="--no-sniffer"
  ```

### 📌 Note importante
Si `mvn` n'est pas reconnu, ajoutez Maven au PATH :
```powershell
$env:Path = "C:\Users\lenovo\Tools\apache-maven-3.9.9\bin;$env:Path"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
```

---

## 📊 Résultats

### Convergence observée (grille 50×50, 50 fourmis)

| Itération | Meilleur chemin | Évolution |
|---|---:|---:|
| 50 | 79.36 | Premier chemin |
| 100 | 77.01 | -3% |
| 150 | 76.08 | -1.2% |
| 200 | 75.01 | -1.4% |
| 300 | **73.25** | **-7.7%** |

### Configuration par défaut

| Paramètre | Valeur |
|---|---|
| Taille grille | 50 × 50 |
| Nombre de fourmis | 50 |
| Mouvement | 8 directions (diagonales incluses) |
| Alpha (phéromones) | 1.0 |
| Beta (heuristique) | 1.0 |
| Évaporation (ρ) | 0.02 |
| Exploration aléatoire | 15% |
| Perception nourriture | 3 cases |
| Stagnation (seuil) | 300 cycles |

---

## 📁 Structure du Projet

```
📦 Ant-Colony-Optimization-with-JADE-SMA
├── 📄 pom.xml                          # Configuration Maven
├── 📄 .gitignore                       # Fichiers ignorés par Git
├── 📄 README.md                        # Documentation
├── 📄 LICENSE                          # Licence MIT
├── 📂 lib/                             # Dépendances JAR
│   ├── 📦 jade.jar
│   ├── 📦 slf4j-api-2.0.12.jar
│   ├── 📦 logback-classic-1.5.3.jar
│   └── 📦 logback-core-1.5.3.jar
├── 📂 src/
│   ├── 📂 main/
│   │   └── 📂 resources/
│   │       └── 📄 logback.xml          # Configuration des logs
│   ├── 📂 agents/
│   │   ├── 📄 AntAgent.java            # Agent fourmi (comportement ACO)
│   │   ├── 📄 EnvironmentAgent.java    # Agent environnement (grille, évaporation)
│   │   ├── 📄 FoodAgent.java           # Agent source de nourriture
│   │   └── 📄 NestAgent.java           # Agent nid (création fourmis)
│   ├── 📂 environment/
│   │   ├── 📄 Grid.java                # Modèle de la grille (phéromones, positions)
│   │   ├── 📄 GridVisualization.java   # Visualisation Swing de base
│   │   ├── 📄 GridPanel.java           # Panneau avec heatmap + meilleur chemin
│   │   ├── 📄 SimulationFrame.java     # Fenêtre GUI interactive
│   │   └── 📄 Position.java            # Coordonnées (x, y)
│   ├── 📂 main/
│   │   └── 📄 LauncherMain.java        # Point d'entrée
│   └── 📂 utils/
│       ├── 📄 Constants.java           # Constantes par défaut
│       ├── 📄 SimulationConfig.java    # Configuration mutable
│       ├── 📄 SimulationRuntimeControl.java # Contrôle runtime (pause, vitesse...)
│       └── 📄 Statistics.java          # Statistiques et validation collective
├── 📂 design/
│   ├── 📂 GAIA/
│   │   └── 📄 01_role_model.md         # Modèle rôles et interactions GAIA
│   └── 📂 AUML/
│       └── 📄 01_state_diagram.md      # Diagrammes d'états et séquence AUML
└── 📂 report/
    └── 📄 main.tex                     # Rapport LaTeX
```

---

## 📚 Documentation

- [GAIA - Modèle de rôles](design/GAIA/01_role_model.md) — Analyse et conception des rôles agents
- [AUML - Diagrammes](design/AUML/01_state_diagram.md) — Diagrammes d'états et de séquence
- [Rapport LaTeX](report/main.tex) — Rapport académique complet

---

## 🛠️ Limitations & Travaux Futurs

### Limitations Actuelles
- Grille sans obstacles (tout est praticable)
- Source de nourriture unique
- Pas d'export CSV des métriques
- Le Sniffer JADE peut saturer la file de messages avec 50 fourmis

### Améliorations Possibles
- [ ] **Obstacles dynamiques** dans la grille
- [ ] **Multiples sources** de nourriture
- [ ] **Export CSV/Excel** des métriques de convergence
- [ ] **Algorithmes hybrides** (ACO + Genetic Algorithm)
- [ ] **Scénario de sauvetage** (évacuation, recherche de victimes)
- [ ] **Tests unitaires** JUnit

---

## 🎓 Valeur Pédagogique

Ce projet est idéal pour apprendre :

| Concept | Implémentation |
|---|---|
| **Systèmes Multi-Agents** | JADE, agents autonomes, comportements |
| **Ant Colony Optimization** | Stigmergie, phéromones, évaporation |
| **Communication FIPA** | ACL messages, DF Service, ontologies |
| **Interface Swing** | Heatmap, rendu temps réel, contrôles |
| **Design Patterns** | TickerBehaviour, CyclicBehaviour, OneShot |
| **Méthodologies de conception** | GAIA, AUML |

---

## 📄 Licence

Ce projet est distribué sous licence **MIT**. Voir le fichier [LICENSE](LICENSE) pour plus de détails.

---

## � Licence

Ce projet est distribué sous licence **MIT**. Voir le fichier [LICENSE](LICENSE) pour plus de détails.

```
MIT License

Copyright (c) 2026 Mohamed El Attar

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.
```

---

## 👥 Authors

- **Mohamed El Attar** — *Master's in AI and Data Science*  
  [![GitHub](https://img.shields.io/badge/GitHub-mohamedelattar15-181717?style=flat-square&logo=github)](https://github.com/mohamedelattar15)  
  [![LinkedIn](https://img.shields.io/badge/LinkedIn-Mohamed%20El%20Attar-0A66C2?style=flat-square&logo=linkedin)](https://linkedin.com/in/mohamedelattar15)

---

> *"Le tout est plus que la somme de ses parties."* — Aristote, *Métaphysique*