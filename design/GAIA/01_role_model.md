# Modèle d'Analyse et Conception GAIA

## Rôles

| Rôle | Permissions | Responsabilités | Activités |
|---|---|---|---|
| **AntAgent** | Lire phéromones, écrire dépôts, perception locale | Explorer la grille, trouver nourriture, retourner au nid | `explore()`, `returnToNest()`, `depositPheromone()`, `chooseNextCell()` |
| **EnvironmentAgent** | Lecture/écriture matrice phéromones, évaporation | Maintenir état global, gérer évaporation, valider chemins | `evaporatePheromones()`, `validatePath()`, `applyEliteReinforcement()`, `detectStagnation()` |
| **NestAgent** | Créer des agents, recevoir les retours | Créer la population de fourmis, synchroniser les cycles | `spawnAnts()`, `acknowledgeReturn()` |
| **FoodAgent** | Marquer position nourriture, signaler arrivée | Notifier les fourmis de l'arrivée à la nourriture | `signalFoodFound()`, `acknowledgeArrival()` |

## Interactions

| Interaction | Initiateur | Répondeur | Description |
|---|---|---|---|
| `FOOD_FOUND` | AntAgent | EnvironmentAgent | Fourmi propose un chemin validé |
| `PATH_ACCEPTED/REJECTED` | EnvironmentAgent | AntAgent | Validation ou rejet du chemin |
| `DIVERSIFY` | EnvironmentAgent | AntAgent | Ordre de diversification |
| `ANT_ARRIVED` | AntAgent | FoodAgent | Notification d'arrivée à la nourriture |
| `ANT_RETURNED` | AntAgent | NestAgent | Notification de retour au nid |
| `NEW_TRIP` | NestAgent | AntAgent | Autorisation de nouveau voyage |
