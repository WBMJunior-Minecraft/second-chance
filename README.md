# Second Chance

When you die, your things go into a grave instead of onto the ground. The grave is your own player head, placed where you died, with "Grave of" and your name floating above it. A skull on your locator bar points you back to it.

## At a glance

- **Minecraft:** 26.1 to 26.4.1
- **Loaders:** Fabric (with Fabric API) and NeoForge
- **Install on:** the server and every player's game
- **Optional:** Curios, Trinkets Updated and Ohmega

## What it does

- **Your head is the grave.** "Grave of" and your name float above it. It holds everything you were carrying: inventory, armor, offhand, the item on your cursor and your experience.
- **A skull on the locator bar** points to your newest unclaimed grave, in any dimension you are in with it.
- **Look before you take.** Right-click the grave to see what is inside and where each item will go, then press **Take everything**. Items go back to the slots they came from, armor goes back on, and anything that no longer fits stays in the grave.
- **Five-minute owner lock.** For five minutes only you can open your grave. After that, anyone can.
- **Mod slots stay put.** Items in Curios, Trinkets Updated and Ohmega slots go into the grave and back into the same slots, instead of dropping on the ground.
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
| `modSlots` | true | Keep Curios, Trinkets Updated and Ohmega slots in the grave. |
| `searchRadius` | 32 | How far to look for room for the grave block. |
| `locatorSkull` | true | Show the skull on the locator bar. |

## Good to know

- With the `keepInventory` game rule on, you keep your things as usual and no grave is made.
- Please use Second Chance as your only grave or corpse mod. It takes the items first, so another one would find nothing to save.
- There is one jar per loader for each 26.x minor version. Pick the one whose name matches your game, for example `second_chance-fabric-26.2-1.0.0.jar` for 26.2.
- On NeoForge, the 26.1 jar needs Minecraft 26.1.2, and each jar needs at least the NeoForge build it was made with: 26.1.2.130, 26.2.0.95, 26.3.0.119 or 26.4.0.25-beta.

## Building

Needs Java 25.

```
./gradlew build              # Minecraft 26.4
./gradlew build -Pmc=26.2    # any of 26.1.2, 26.2, 26.3, 26.4
```

Jars land in `fabric/build/libs` and `neoforge/build/libs`, named for their Minecraft version. Each version's game, loader and test-mod versions are in `versions/<mc>.properties`, and the few lines of code that differ between versions are in `src/compat` (`common/src/compat/mc26_<minor>`, and `pre26_4`/`mc26_4` in each loader).

Tests:

```
./gradlew :fabric:runGameTest :neoforge:runGameTestServer
./gradlew :fabric:runGameTest -PslotMods          # with Trinkets Updated and Ohmega
./gradlew :neoforge:runGameTestServer -PslotMods  # with Curios, Trinkets Updated and Ohmega
scripts/run-client-xvfb.sh                        # real client test with screenshots (Linux)
```

Add `-Pmc=<version>` to any of these to test another Minecraft version.

What changed in each version is in [CHANGELOG.md](CHANGELOG.md), and releasing is described in [RELEASING.md](RELEASING.md). The design notes are in [docs/DESIGN.md](docs/DESIGN.md).

## Credits

Made by WBMJunior, with Claude as co-author.

## License

Copyright (C) 2026 Wesley Myers

Second Chance is licensed under the GNU Lesser General Public License, version 3 only (LGPL-3.0-only). You're welcome to use it in any modpack or server, and to fork it, as long as changes to the mod itself stay open source under the same license. The terms are in [LICENSE.md](LICENSE.md), and the GPL-3.0 text they build on is in [COPYING](COPYING).

---

Nothing in this world is permanent, but truths like math clearly are. I hope you see the order of our universe and realize its creator is intentional. He desires a relationship with you. Jesus loves you, died for you, and lives again that you can live again free from the chains of evil. He has transformed my life, I pray He transforms yours. God bless!
