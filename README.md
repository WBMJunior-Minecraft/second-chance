# Second Chance

When you die, your things go into a grave instead of onto the ground. The grave is your own player head, placed where you died, with "Grave of" and your name floating above it. A skull above your hotbar points you back to it.

## At a glance

- **Minecraft:** 1.21.1. This is the `1.21.1` branch, and the [`main` branch](https://github.com/WBMJunior-Minecraft/second-chance-graves) is for 26.1 to 26.4.1
- **Loaders:** Fabric (with Fabric API) and NeoForge 21.1.60 or newer
- **Install on:** the server and every player's game
- **Optional:** Curios, Trinkets, Accessories and Ohmega

## What it does

- **Your head is the grave.** "Grave of" and your name float above it. It holds everything you were carrying: inventory, armor, offhand, the item on your cursor and your experience.
- **A skull above your hotbar** slides left and right to point to your newest unclaimed grave, whenever you're in the same dimension as it.
- **Look before you take.** Right-click the grave to see what is inside and where each item will go, then press **Take everything**. Items go back to the slots they came from, armor goes back on, and anything that no longer fits stays in the grave.
- **Five-minute owner lock.** For five minutes only you can open your grave. After that, anyone can.
- **Mod slots stay put.** Items in Curios, Trinkets, Accessories and Ohmega slots go into the grave and back into the same slots, instead of dropping on the ground.
- **One grave, no duplicates.** Second Chance takes the items as soon as a death is certain, before anything drops, so nothing is saved twice. If another mod's charm can still save you, it gets to do that first.
- **Safe in odd places.** Graves avoid lava and water, stay right under you after a fall into the void (at the lowest block if there is nothing below), ignore explosions and survive restarts. If there is truly no room for a block, your items are still kept, and `/secondchance claim` gets them back.

## How to use it

Go back to your grave and right-click it. You'll see what's inside and where each item will go, and **Take everything** gives it all back.

| Command | Who | What it does |
| --- | --- | --- |
| `/secondchance list` | Everyone | Shows your graves, numbered |
| `/secondchance claim` | Everyone | Opens your grave that has no block, or one within 4 blocks of you |
| `/secondchance claim <number>` | Everyone | Opens the grave with that number if you're within 8 blocks of it, or tells you where it is |
| `/secondchance list <player>` | Operators | Shows a player's graves |
| `/secondchance open <player> [number]` | Operators | Looks inside a player's grave |
| `/secondchance restore <player> [number]` | Operators | Gives a grave back to its owner |

## Settings

`config/second-chance.properties`, read at startup:

| Setting | Default | What it does |
| --- | --- | --- |
| `ownerLockSeconds` | 300 | Seconds a grave stays locked to its owner. |
| `xp` | vanilla | Experience kept in the grave: `vanilla`, `all` or `none`. |
| `captureOtherDrops` | true | Also keep other items that drop when you die, such as items from mods. |
| `modSlots` | true | Keep Curios, Trinkets, Accessories and Ohmega slots in the grave. |
| `searchRadius` | 32 | How far to look for room for the grave block. |
| `locatorSkull` | true | Show the skull above the hotbar. |

## Good to know

- With the `keepInventory` game rule on, you keep your things as usual and no grave is made.
- Please use Second Chance as your only grave or corpse mod. It takes the items first, so another one would find nothing to save.

### Differences from the 26.x version

- Minecraft 1.21.1 has no locator bar, so the mod draws its own on the experience bar. It has no game rule: turn it off with `locatorSkull`.
- On Fabric, slots come from Trinkets and Accessories instead of Trinkets Updated.
- Graves are saved in a different place. If you upgrade a 1.21.1 world to 26.x, take everything out of your graves first, because the 26.x version doesn't read the old file (it leaves it alone). The settings file is the same.

## Building

Needs Java 21.

```
./gradlew build --configure-on-demand
```

Jars land in `fabric/build/libs` and `neoforge/build/libs`. The game, loader and test-mod versions are in `versions/1.21.1.properties`, and the code that differs most from 26.x is in `common/src/compat/mc1_21_1`.

Tests:

```
./gradlew :fabric:runGameTest :neoforge:runGameTestServer
./gradlew :fabric:runGameTest -PslotMods          # with Trinkets, Accessories and Ohmega
./gradlew :neoforge:runGameTestServer -PslotMods  # with Curios, Accessories and Ohmega
scripts/run-client-xvfb.sh fabric                 # real client test with screenshots (Linux); or neoforge
```

What changed in each version is in [CHANGELOG.md](CHANGELOG.md), and releasing is described in [RELEASING.md](RELEASING.md). The design notes are in [docs/DESIGN.md](docs/DESIGN.md).

## Credits

Made by WBMJunior, with Claude as co-author.

## License

Copyright (C) 2026 Wesley Myers

Second Chance is licensed under the GNU Lesser General Public License, version 3 only (LGPL-3.0-only). You're welcome to use it in any modpack or server, and to fork it, as long as changes to the mod itself stay open source under the same license. The terms are in [LICENSE.md](LICENSE.md), and the GPL-3.0 text they build on is in [COPYING](COPYING).

---

Nothing in this world is permanent, but truths like math clearly are. I hope you see the order of our universe and realize its creator is intentional. He desires a relationship with you. Jesus loves you, died for you, and lives again that you can live again free from the chains of evil. He has transformed my life, I pray He transforms yours. God bless!
