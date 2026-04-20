# Ant Colony Optimization with JADE SMA

## Overview

This project is a Java simulation of an ant colony based on:

- ACO (Ant Colony Optimization)
- SMA / MAS (Systeme Multi-Agents / Multi-Agent System)
- JADE for agent orchestration
- Swing for grid visualization

The simulation models a colony of ants that explores a grid, discovers food, deposits pheromones, and gradually converges toward a stronger path between the nest and the food source.

## Main Idea

Each ant is modeled as an autonomous agent.

The colony behavior emerges from:

- local probabilistic exploration
- pheromone deposition
- pheromone evaporation
- collective path confirmation
- selective reinforcement by the environment agent
- explicit JADE feedback messages from the environment to the ants

This creates a simple form of distributed collective intelligence.

## Project Architecture

### `src/main`

- `LauncherMain.java`
  Starts the JADE platform, launches the environment agent, and keeps the JADE Sniffer enabled by default. The Sniffer can still be disabled with `--no-sniffer`.

### `src/agents`

- `EnvironmentAgent.java`
  Manages the shared environment, evaporation, elite reinforcement, stagnation detection, visualization refresh, and feedback messages to ants.

- `AntAgent.java`
  Represents an ant agent that explores, memorizes its path, deposits pheromones, notifies the environment when food is found, and reacts to environment feedback.

### `src/environment`

- `Grid.java`
  Shared pheromone grid and ant positions.

- `GridVisualization.java`
  Swing-based real-time visualization of the simulation.

- `Position.java`
  Immutable coordinate object.

### `src/utils`

- `Constants.java`
  All simulation parameters.

- `Statistics.java`
  Tracks best path, confirmations, stagnation, and reinforcement progression.

## Implemented Features

- Multi-agent simulation using JADE
- Shared pheromone-based environment
- Probabilistic movement using pheromones and direction persistence
- Local food attraction
- Anti-loop exploration penalties
- Collective path validation
- Elite reinforcement of the best confirmed path
- Differentiated evaporation
- Stagnation detection and diversification
- Grid visualization with Swing
- Bidirectional JADE communication between ants and environment
- Configurable Sniffer launch with default enabled behavior

## Agent Communication Model

### Ant to Environment

Ants send:

- `FOOD_FOUND:factor:signature`

This message tells the environment that:

- food has been found
- a reinforcement factor is proposed
- the current best path signature is attached

### Environment to Ants

The environment now sends:

- `PATH_ACCEPTED:factor:confirmations`
- `PATH_REJECTED:reason`
- `DIVERSIFY`

Effects:

- accepted paths confirm that reinforcement has been applied
- rejected paths trigger more exploration on the ant side
- diversification broadcasts push the colony back toward exploration

## Current Algorithm Logic

1. The environment initializes the grid, nest, and food position.
2. Multiple ant agents are launched.
3. Each ant explores neighboring cells using a probabilistic decision rule.
4. When food is found, the ant deposits pheromones and records its path.
5. The ant sends a `FOOD_FOUND` message to the environment.
6. The environment evaluates whether the path matches the current best path.
7. The environment accepts or rejects the recruitment.
8. Ants adapt their exploration level based on the feedback.
9. The environment evaporates pheromones over time.
10. If no improvement occurs for too long, diversification resets non-elite traces and broadcasts `DIVERSIFY`.

## Build

From the project root:

```powershell
javac -cp "lib/jade.jar;src" -d bin src\utils\*.java src\environment\*.java src\agents\*.java src\main\*.java
```

## Run

With Sniffer enabled:

```powershell
java -cp "lib/jade.jar;bin" main.LauncherMain
```

Without Sniffer:

```powershell
java -cp "lib/jade.jar;bin" main.LauncherMain --no-sniffer
```

## Strengths

- Clear separation between agents, environment, and utilities
- Good educational example of ACO + MAS concepts
- Improved collective validation logic
- Explicit bidirectional communication between agents
- Safer shared-state access in the grid
- Swing refresh handled correctly on the UI thread

## Current Limitations

- The project still uses a centralized shared-memory model inside one JADE container
- Heavy Sniffer usage may slow down large message volumes
- Some files still show encoding artifacts in comments or console strings
- There are no automated tests yet

## Recommended Next Improvements

- Add obstacles to the grid
- Add performance logging or convergence metrics export
- Normalize file encoding to UTF-8
- Add unit tests for `Statistics` and `Grid`
- Expose simulation parameters through command-line arguments

## Educational Value

This repository is especially useful for:

- students learning JADE
- students studying ACO
- demonstrations of emergent behavior in multi-agent systems
- small academic simulation projects in Java

## Author Notes

The active core of the project is in:

- `src/agents`
- `src/environment`
- `src/utils`
- `src/main`

The Sniffer is kept enabled by default because it helps observe real JADE communication between agents during the simulation.
