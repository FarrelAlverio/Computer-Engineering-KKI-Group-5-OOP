# Development Progress

| Feature | Status | Owner | Notes |
|---|---|---|---|
| Player movement + jump | Planned | — | |
| Platforms + collision | Planned | — | |
| Health + respawn | Planned | — | |
| Weapons | Planned | — | |
| Boss + ending scene | Planned | — | |
| Coins and Easter Eggs | Implemented | Calista | Five coins and two eggs in the current map |
| Gameplay HUD | Implemented | Calista | Shows current HP, coins, and Easter Eggs |

## Calista's demo

1. Run the desktop game from `game-client` with `gradlew.bat :lwjgl3:run` on Windows.
2. Move right with **D** to collect a coin. Walk back through the same spot to show that it only counts once.
3. Use **Space** to jump into a floating Easter Egg. The egg disappears and its HUD counter increases.
4. Touch the red spikes to show the health bar losing one point. At zero HP, press **R** to retry. Collected items and their counters are kept.

Presentation note: Each collectible checks its rectangle against the player's hitbox. The game updates the counters when an item is picked up, and the HUD draws the current values each frame. The spikes let us demo the health bar on the current map.
