# Second Chance

When you die, your things go into a grave instead of onto the ground. The grave is your own player head, placed where you died, and a skull above your hotbar points you back to it.

This is the Minecraft 1.21.1 branch, for Fabric (with Fabric API) and NeoForge 21.1.60 or newer. The [main branch](https://github.com/WBMJunior-Minecraft/second-chance-graves) is for Minecraft 26.x. Both have the same features, commands and settings; the few differences are listed [below](#differences-from-the-26x-version).

## What it does

- **Your head is the grave.** "Grave of" and your name float above it. It holds everything you were carrying: inventory, armor, offhand, the item on your cursor and your experience.
- **A skull above your hotbar** slides left and right to point to your newest unclaimed grave, whenever you're in the same dimension as it.
- **Look before you take.** Right-click the grave to see what is inside and where each item will go, then press **Take everything**. Items go back to the slots they came from, armor goes back on, and anything that no longer fits stays in the grave.
- **Five-minute owner lock.** For five minutes only you can open your grave. After that, anyone can.
- **Mod slots stay put.** Items in Curios, Trinkets, Accessories and Ohmega slots go into the grave and back into the same slots, instead of dropping on the ground.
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
| `modSlots` | true | Keep Curios, Trinkets, Accessories and Ohmega slots in the grave. |
| `searchRadius` | 32 | How far to look for room for the grave block. |
| `locatorSkull` | true | Show the skull above the hotbar. |

## Differences from the 26.x version

- Minecraft 1.21.1 has no locator bar, so the mod draws its own on the experience bar. It has no game rule: turn it off with `locatorSkull`.
- On Fabric, slots come from Trinkets and Accessories instead of Trinkets Updated.
- Graves are saved in a different place. If you upgrade a 1.21.1 world to 26.x, take everything out of your graves first, because the 26.x version doesn't read the old file (it leaves it alone). The settings file is the same.

## Building

Needs Java 21.

```
./gradlew build --configure-on-demand
```

Jars land in `fabric/build/libs` and `neoforge/build/libs`. The game, loader and test-mod versions are in `versions/1.21.1.properties`, and the code that differs most from 26.x is in `common/src/compat/mc1_21_1`. Releasing is described in [RELEASING.md](RELEASING.md).

Tests:

```
./gradlew :fabric:runGameTest :neoforge:runGameTestServer
./gradlew :fabric:runGameTest -PslotMods          # with Trinkets, Accessories and Ohmega
./gradlew :neoforge:runGameTestServer -PslotMods  # with Curios, Accessories and Ohmega
scripts/run-client-xvfb.sh fabric                 # real client test with screenshots (Linux); or neoforge
```

## Authors

WBMJunior and Claude.

## License

LGPL-3.0-only. See [LICENSE.md](LICENSE.md) for the LGPL-3.0 terms and [COPYING](COPYING) for the GPL-3.0 text they build on. You can use the mod in any modpack or server, and if you change its code and share the result, those changes stay under the same license.

---

Nothing in this world is permanent, but truths like math clearly are. I hope you see the order of our universe and realize its creator is intentional. He desires a relationship with you. Jesus loves you, died for you, and lives again that you can live again free from the chains of evil. He has transformed my life, I pray He transforms yours. God bless!
