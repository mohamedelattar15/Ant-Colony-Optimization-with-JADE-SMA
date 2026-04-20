# 🐜 Ant Colony Optimization with JADE (SMA)

![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=java&logoColor=white)
![JADE](https://img.shields.io/badge/Framework-JADE-blue?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)

Une implémentation experte d'une colonie de fourmis utilisant les **Systèmes Multi-Agents (SMA)** et l'algorithme **ACO (Ant Colony Optimization)** sur la plateforme JADE.

---

## 🎯 Aperçu du Projet

Ce projet simule le comportement émergent d'une colonie de fourmis. Chaque fourmi est un **agent autonome** qui explore son environnement, découvre des ressources et communique via stigmergie (phéromones) et messages directs pour optimiser le chemin entre le nid et la nourriture.

### 🌟 Points Forts
- **Intelligence Distribuée** : Pas de contrôle central, le chemin émerge des interactions.
- **Validation Collective** : Le système ne valide une route qu'après confirmation par plusieurs agents.
- **Adaptation Dynamique** : Capacité à gérer la stagnation par diversification automatique.

---

## 🏗️ Architecture du Projet

```text
AntColony_SMA/
├── 📂 bin/                   # Fichiers compilés (.class)
├── 📂 lib/                   # Librairies (jade.jar)
├── 📂 src/
│   ├── 📂 agents/            # Intelligence des Agents (Ant, Environment)
│   ├── 📂 environment/       # Modèle du monde (Grid, Position, UI)
│   ├── 📂 main/              # Point d'entrée (Launcher)
│   └── 📂 utils/             # Logique ACO & Statistiques
└── 📄 README.md              # Documentation technique principale
```

---

## 🚀 Fonctionnalités Implémentées

### 🧠 Intelligence SMA & ACO
- [x] **Mouvement Probabiliste** : Basé sur les phéromones et la persistance de direction.
- [x] **Anticipation Locale** : Attraction vers la nourriture à courte distance.
- [x] **Mécaniques Anti-Boucle** : Pénalités sur les cases visitées et le backtracking.
- [x] **Évaporation Différenciée** : Protection des chemins confirmés, nettoyage rapide du bruit.
- [x] **Diversification** : Reset partiel des traces en cas de stagnation prolongée.

### 📡 Communication JADE
- **Messages `FOOD_FOUND`** : Les fourmis notifient l'environnement avec une signature de chemin.
- **Validation du Recrutement** : L'environnement accepte ou rejette les renforts selon la pertinence du chemin.
- **Visualisation Sniffer** : Support natif du Sniffer JADE pour observer les flux de messages.

---

## 💻 Installation et Utilisation

### 1️⃣ Compilation
```powershell
javac -cp "lib/jade.jar;src" -d bin src\utils\*.java src\environment\*.java src\agents\*.java src\main\*.java
```

### 2️⃣ Exécution
```powershell
# Lancer avec visualisation et Sniffer
java -cp "lib/jade.jar;bin" main.LauncherMain
```

---

## 📊 Modèle de Communication

> [!IMPORTANT]
> **Ant → Environment**
> `FOOD_FOUND:factor:signature`
> Permet de proposer un renforcement de phéromones basé sur la qualité du chemin trouvé.

> [!TIP]
> **Environment → Ant (Logic)**
> L'environnement agit comme une mémoire globale qui valide et coordonne l'effort collectif.

---

## 🛠️ Limitations Actuelles & Futur

> [!WARNING]
> **Limitations**
> - Modèle de mémoire partagée centralisé par l'agent Environnement.
> - Charge CPU élevée lors de l'utilisation intensive du Sniffer JADE (MessageManager saturation).

> [!NOTE]
> **Prochaines Améliorations**
> - Ajout d'obstacles complexes dans la grille.
> - Exportation des métriques de convergence vers CSV/Excel.
> - Gestion de plusieurs sources de nourriture simultanées (Scénario Sauvetage).

---

## 🎓 Valeur Pédagogique

Ce dépôt est idéal pour apprendre :
- La programmation d'agents avec **JADE**.
- Les concepts de **Calcul Naturel** et d'Optimisation.
- La mise en œuvre de **comportements émergents**.

---
**Auteur :** [mohamedelattar15](https://github.com/mohamedelattar15)