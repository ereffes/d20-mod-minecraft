[README.md](https://github.com/user-attachments/files/36745688/README.md)
# D20 Mod

A D20 roll for the player's actions. Fabric, Minecraft 1.21.1, requires Fabric API.
The mod is available in English and Russian and follows the game language.

## Modes
`/d20 mode adventure|chaos|madness` (needs operator rights or cheats). The mode can also be switched
with a button in the pause menu (Esc), top left. `/d20` shows the current mode, `/d20 reload`
rereads `config/d20mod.json`.

- adventure: checks only in combat and trading.
- chaos (default): all checks.
- madness: chaos plus special events after crits.

## Settings
Pause menu: mode and world freeze buttons and the "D20 Settings" screen. Everything, including event
weights (`eventWeights`), rare reward chances (`rareChances`) and roll duration (`rollMillis`),
is stored in `config/d20mod.json`; run `/d20 reload` after editing it.

## Events in Madness mode
After a natural 1 or 20 a context-fitting event may happen. Rare rewards are checked separately,
no more than once every 20 minutes.

## Building
`./gradlew build` (Java 21 or newer), the JAR appears in `build/libs/`.
