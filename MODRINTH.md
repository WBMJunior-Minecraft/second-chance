<!-- Modrinth listing for Second Chance. It covers both 26.x and 1.21.1, so the same text
     fits the one project once the 1.21.1 jars are up. Paste everything below the line into the
     project's Description; the other fields are listed here for reference.
     Name: Second Chance
     Slug: second-chance-graves
     Summary: Graves that keep everything. Your head marks the spot, a skull points to it, and modded slots come back where they were.
     Categories: Game Mechanics, Utility
     Environment: Client and server, required on both
     License: LGPL-3.0-only
     Source: https://github.com/WBMJunior-Minecraft/second-chance-graves
     Issues: https://github.com/WBMJunior-Minecraft/second-chance-graves/issues
-->
---

When you die, your things go into a grave instead of onto the ground. The grave is your own player head, placed where you died, with "Grave of" and your name floating above it. A skull at the bottom of your screen points you back to it.

For Minecraft 1.21.1 and every 26.x release (26.1 to 26.4.1), on Fabric (needs Fabric API) and NeoForge. On NeoForge, 1.21.1 needs NeoForge 21.1.60 or newer, the 26.1 jar needs Minecraft 26.1.2, and each 26.x jar needs at least the NeoForge build it was made with (26.1.2.130, 26.2.0.95, 26.3.0.119 or 26.4.0.25-beta).

## What it does

- **Your head is the grave.** It holds everything you were carrying: inventory, armor, offhand, the item on your cursor and your experience.
- **A skull** points to your newest unclaimed grave: on the locator bar in 26.x, and on a bar of its own above your hotbar in 1.21.1, which has no locator bar.
- **Look before you take.** Right-click the grave to see what's inside and where each item will go, then press **Take everything**. Items go back to the slots they came from, armor goes back on, and anything that no longer fits stays in the grave.
- **Five-minute owner lock.** For five minutes only you can open your grave. After that, anyone can.
- **Mod slots stay put.** Items in Curios, Trinkets Updated and Ohmega slots go into the grave and back into the same slots, instead of dropping on the ground. On 1.21.1 that's Curios, Trinkets, Accessories and Ohmega.
- **One grave, no duplicates.** Second Chance takes the items before other death-saving mods see them, so nothing is saved twice.
- **Safe in odd places.** Graves avoid lava and water, ignore explosions and survive restarts. Fall into the void and the grave sits right under where you fell, on the lowest block if there's nothing below. If there's truly no room for a block, your items are still kept for `/secondchance claim`.
- **keepInventory** is respected: with it on, no grave is made.

## Commands

- `/secondchance list` shows your graves, numbered.
- `/secondchance claim` opens your grave that has no block, or one within 4 blocks of you.
- `/secondchance claim <number>` opens your grave with that number. A grave with a block opens when you're within 8 blocks of it; otherwise you're told where it is.
- Operators: `/secondchance list <player>`, `/secondchance open <player> [number]` to look inside a player's grave, and `/secondchance restore <player> [number]` to give a grave back to its owner.

## Settings

`config/second-chance.properties`, read at startup:

| Setting | Default | What it does |
| --- | --- | --- |
| `ownerLockSeconds` | 300 | Seconds a grave stays locked to its owner |
| `xp` | vanilla | Experience kept in the grave: `vanilla`, `all` or `none` |
| `captureOtherDrops` | true | Also keep other items that drop when you die, such as items from mods |
| `modSlots` | true | Keep items from other mods' slots in the grave |
| `searchRadius` | 32 | How far to look for room for the grave block |
| `locatorSkull` | true | Show the skull that points to your grave |

The settings file is the same on 1.21.1 and 26.x. Graves aren't: if you upgrade a 1.21.1 world to 26.x, take everything out of your graves first.

## License

LGPL-3.0-only. Use it in any modpack or server, and fork it, as long as changes to Second Chance itself stay open source under the same license. By WBMJunior and Claude.

---

**Nothing in this world is permanent, but truths like math clearly are. I hope you see the order of our universe and realize its creator is intentional. He desires a relationship with you. Jesus loves you, died for you, and lives again that you can live again free from the chains of evil. He has transformed my life, I pray He transforms yours. God bless!**
