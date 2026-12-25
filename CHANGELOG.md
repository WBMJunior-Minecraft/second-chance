# Changelog

## 1.0.0

First release, for every Minecraft 26.x release (26.1 to 26.4.1) on Fabric and NeoForge, with one jar per loader for each 26.x minor version. On NeoForge, 26.1 needs Minecraft 26.1.2.

- When you die, everything you carried goes into a grave: your own player head, placed where you died, with "Grave of" and your name floating above it.
- A skull on the locator bar points to your newest unclaimed grave.
- Right-click the grave to see what's inside and where each item will go, then take everything back. Items return to the slots they came from, armor goes back on, and what doesn't fit stays in the grave.
- Curios, Trinkets Updated and Ohmega slots are kept and restored too.
- Graves stay locked to their owner for 5 minutes.
- Second Chance takes the items as soon as a death is certain, before anything drops, so nothing is saved twice. Charms from other mods that save you still work.
- Graves avoid lava and water, survive explosions and restarts, and a fall into the void leaves the grave right under where you fell.
- `/secondchance list` and `/secondchance claim [number]`, plus operator commands to open or restore anyone's grave.
- Settings in `config/second-chance.properties`.
