# FPV Drone (Fabric, Minecraft 1.21.6)

Adds an FPV drone, a remote controller and a drone warhead.
No mixins, no overwrites: only Fabric API events/registries, so it is safe next to other mods.

## Build
Requires JDK 21 and Gradle 8.14+ (run `gradle wrapper` once, or import the project into IntelliJ IDEA).
`./gradlew build` -> `build/libs/fpvdrone-1.0.0.jar`

## Recipes
- Drone: `I.I / .D. / RIR` (I iron ingot, D diamond, R redstone). Crafting it grants the advancement "Eyes in the Sky".
- Remote: `.C. / IRI / .I.` (iron, copper ingot, redstone).
- Warhead: `.C. / GGG / GGG` (copper ingot, gunpowder).

## Usage
1. Right-click the top of a solid block with the drone to place it.
2. Right-click the drone with the remote: "Drone bound to the remote".
3. Right-click the drone with a warhead (only after binding) to mount it underneath.
4. Right-click with the remote in the air to take off. The pilot stands still and sees through the drone camera.
   WASD move along the view direction, Space up, Shift down, Ctrl fast, V toggles third person, G detonates, X (or right-click the remote) disconnects.
5. Crashing a loaded drone into a block or entity at speed explodes it (power 6 vs TNT 4). Arrows can shoot it down.
6. Sneak + empty hand right-click picks the drone up.
