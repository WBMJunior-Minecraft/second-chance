# Second Chance

When you die, your things go into a grave instead of onto the ground. The grave is your own player head, placed where you died, and a skull on your locator bar points you back to it.

For every Minecraft 26.x release (26.1 to 26.4.1), on Fabric and NeoForge. There is one jar per loader for each 26.x minor version: pick the one whose name matches your game, for example `second_chance-fabric-26.2-1.0.0.jar` for 26.2. On NeoForge, the 26.1 jar needs Minecraft 26.1.2, and each jar needs at least the NeoForge build it was made with (26.1.2.130, 26.2.0.95, 26.3.0.119 or 26.4.0.25-beta).

## What it does

- **Your head is the grave.** "Grave of" and your name float above it. It holds everything you were carrying: inventory, armor, offhand, the item on your cursor and your experience.
- **A skull on the locator bar** points to your newest unclaimed grave, in any dimension you are in with it.
- **Look before you take.** Right-click the grave to see what is inside and where each item will go, then press **Take everything**. Items go back to the slots they came from, armor goes back on, and anything that no longer fits stays in the grave.
- **Five-minute owner lock.** For five minutes only you can open your grave. After that, anyone can.
- **Mod slots stay put.** Items in Curios, Trinkets Updated and Ohmega slots go into the grave and back into the same slots, instead of dropping on the ground.
- **One grave, no duplicates.** Second Chance takes the items before other death-saving mods see them, so nothing is saved twice.
- **Safe in odd places.** Graves avoid lava and water, stay right under you after a fall into the void (at the lowest block if there is nothing below), ignore explosions and survive restarts. If there is truly no room for a block, your items are still kept, and `/secondchance claim` gets them back.
- **keepInventory** is respected: with it on, no grave is made.

## Commands

- `/secondchance list` shows your graves.
- `/secondchance claim` takes a grave that has no block, or opens one within 4 blocks of you.
- `/secondchance claim <number>` opens your grave with that number from the list. A grave with a block opens when you're within 8 blocks of it; otherwise you're told where it is.
- Operators: `/secondchance list <player>`, `/secondchance open <player> [n]` to look inside a player's grave, and `/secondchance restore <player> [n]` to give a grave back to its owner.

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

## Building

Needs Java 25.

```
./gradlew build              # Minecraft 26.4
./gradlew build -Pmc=26.2    # any of 26.1.2, 26.2, 26.3, 26.4
```

Jars land in `fabric/build/libs` and `neoforge/build/libs`, named for their Minecraft version. Each version's game, loader and test-mod versions are in `versions/<mc>.properties`, and the few lines of code that differ between versions are in `src/compat` (`common/src/compat/mc26_<minor>`, and `pre26_4`/`mc26_4` in each loader). Releasing is described in [RELEASING.md](RELEASING.md).

Tests:

```
./gradlew :fabric:runGameTest :neoforge:runGameTestServer
./gradlew :fabric:runGameTest -PslotMods          # with Trinkets Updated and Ohmega
./gradlew :neoforge:runGameTestServer -PslotMods  # with Curios, Trinkets Updated and Ohmega
scripts/run-client-xvfb.sh                        # real client test with screenshots (Linux)
```

Add `-Pmc=<version>` to any of these to test another Minecraft version.

## Authors

WBMJunior and Claude.

## License

LGPL-3.0-only. See [LICENSE.md](LICENSE.md) for the LGPL-3.0 terms and [COPYING](COPYING) for the GPL-3.0 text they build on. You can use the mod in any modpack or server, and if you change its code and share the result, those changes stay under the same license.

---

Nothing in this world is permanent, but truths like math clearly are. I hope you see the order of our universe and realize its creator is intentional. He desires a relationship with you. Jesus loves you, died for you, and lives again that you can live again free from the chains of evil. He has transformed my life, I pray He transforms yours. God bless!
