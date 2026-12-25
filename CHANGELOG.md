# Changelog

## 1.0.0

First release for Minecraft 1.21.1, on Fabric and NeoForge (21.1.60 or newer). It has everything the 26.x version has.

- When you die, everything you carried goes into a grave: your own player head, placed where you died, with "Grave of" and your name floating above it.
- A skull above your hotbar points to your newest unclaimed grave. Minecraft 1.21.1 has no locator bar, so Second Chance draws its own.
- Right-click the grave to see what's inside and where each item will go, then take everything back. Items return to the slots they came from, armor goes back on, and what doesn't fit stays in the grave.
- Curios, Trinkets, Accessories and Ohmega slots are kept and restored too.
- Graves stay locked to their owner for 5 minutes.
- Second Chance takes the items as soon as a death is certain, before anything drops, so nothing is saved twice. Charms from other mods that save you still work.
- Graves avoid lava and water, survive explosions and restarts, and a fall into the void leaves the grave right under where you fell.
- `/secondchance list` and `/secondchance claim [number]`, plus operator commands to open or restore anyone's grave.
- Settings in `config/second-chance.properties`.
