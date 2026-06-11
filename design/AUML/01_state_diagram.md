# Diagramme d'États AUML - AntAgent

```
                    ┌─────────────┐
                    │   Initial   │
                    └──────┬──────┘
                           │
                           ▼
                    ┌─────────────┐
              ┌────>│  EXPLORING  │
              │     └──────┬──────┘
              │            │
              │            │ moveAnt() + cellule == nourriture
              │            ▼
              │     ┌─────────────┐
              │     │ FOUND_FOOD  │
              │     └──────┬──────┘
              │            │
              │            │ deposePheromones() + simplifyPath()
              │            ▼
              │     ┌─────────────┐
              │     │  RETURNING  │
              │     └──────┬──────┘
              │            │
              │            │ cellule == nid
              │            ▼
              │     ┌─────────────┐
              │     │    IDLE     │
              │     └──────┬──────┘
              │            │
              │            │ idleDelay écoulé
              └────────────┘
              
              ┌──────────────────────────────┐
              │  Timeout: stepsSinceLastFood │
              │  > 2000 → RETURNING (sans    │
              │  nourriture)                 │
              └──────────────────────────────┘
```

## Diagramme de Séquence - Découverte de chemin

```
AntAgent            EnvironmentAgent      FoodAgent       NestAgent
   │                     │                   │              │
   │──REQUEST_NEIGHBORS─>│                   │              │
   │<──NEIGHBOR_RESPONSE─│                   │              │
   │                     │                   │              │
   │ (choisit prochaine cellule)             │              │
   │                     │                   │              │
   │═══ (chaque pas) ═══>│ (met à jour position)           │
   │                     │                   │              │
   │─────ANT_ARRIVED────>│                   │              │
   │                     │                   │──INFORM────>│
   │<────────────────────│                   │──FOOD_FOUND─│
   │                     │                   │              │
   │────FOOD_FOUND──────>│                   │              │
   │                     │ (valide signature)│              │
   │<──PATH_ACCEPTED─────│                   │              │
   │                     │ (applique renfort)│              │
   │                     │                   │              │
   │ (retour au nid)     │                   │              │
   │                     │                   │              │
   │────ANT_RETURNED────>│                   │              │
   │                     │                   │──INFORM────>│
   │<────────────────────│                   │──NEW_TRIP───│
   │                     │                   │              │
```
