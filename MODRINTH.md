<!--
Modrinth page for Second Chance. Paste everything below this comment into the project's Description.
This copy already lists Minecraft 1.21.1. Use it once the 1.21.1 version is released, and copy it to the main branch then.

Name: Second Chance
Slug: second-chance-graves
Summary: When you die, your things wait for you in a grave. Your own head marks the spot, a skull points the way back, and everything returns to the slot it came from.
Categories: Game Mechanics, Utility
Environment: Client and server, required on both
License: LGPL-3.0-only
Source: https://github.com/WBMJunior-Minecraft/second-chance-graves
Issues: https://github.com/WBMJunior-Minecraft/second-chance-graves/issues
-->

When you die, your things go into a grave instead of onto the ground. The grave is your own player head, placed where you died, with "Grave of" and your name floating above it. A skull at the bottom of your screen points you back to it.

## At a glance

- **Minecraft:** 1.21.1, and 26.1 to 26.4.1
- **Loaders:** Fabric (with Fabric API) and NeoForge
- **Install on:** the server and every player's game
- **Optional:** Curios, Trinkets Updated and Ohmega. On 1.21.1: Curios, Trinkets, Accessories and Ohmega

## What it does

- **Keeps everything:** the grave holds your inventory, armor, off hand, the item on your cursor and your experience.
- **Shows the way back:** a skull points to your newest unclaimed grave. It's on the locator bar in 26.x, and on its own bar above the hotbar in 1.21.1.
- **Puts things back where they were:** items return to the slots they came from and armor goes back on. Anything that no longer fits stays in the grave.
- **Remembers mod slots:** items in the slots those mods add go into the grave and back into the same slots.
- **Stays yours for a while:** for five minutes only you can open your grave. After that, anyone can.
- **Makes one grave and no duplicates:** Second Chance takes the items as soon as a death is certain, before anything drops, so nothing is saved twice. If another mod's charm can still save you, it gets to do that first.
- **Stays safe in odd places:** graves avoid lava and water, ignore explosions and survive restarts. If you fall into the void, the grave sits right under where you fell. If there's truly no room for a block, your items are still kept for you to claim with a command.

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

The settings are in `config/second-chance.properties` and are read when the game or server starts.

| Setting | Default | What it does |
| --- | --- | --- |
| `ownerLockSeconds` | `300` | Seconds a grave stays locked to its owner |
| `xp` | `vanilla` | Experience kept in the grave: `vanilla`, `all` or `none` |
| `captureOtherDrops` | `true` | Also keeps other items that drop when you die, such as items from mods |
| `modSlots` | `true` | Keeps the slots other mods add in the grave |
| `searchRadius` | `32` | How far to look for room for the grave block |
| `locatorSkull` | `true` | Shows the skull that points to your grave |

## Good to know

- **Before you upgrade a 1.21.1 world to 26.x,** please take everything out of your graves. The 26.x version doesn't read graves saved by 1.21.1.
- With the `keepInventory` game rule on, you keep your things as usual and no grave is made.
- Please use Second Chance as your only grave or corpse mod. It takes the items first, so another one would find nothing to save.
- On NeoForge, please use a recent build: at least 21.1.60, 26.1.2.130, 26.2.0.95, 26.3.0.119 or 26.4.0.25-beta for your version. On 26.1, that means Minecraft 26.1.2.

## Thank you

Thank you for giving Second Chance a try. If something isn't working or you have an idea, please feel free to tell me on [GitHub](https://github.com/WBMJunior-Minecraft/second-chance-graves/issues).

Made by WBMJunior, with Claude as co-author. Licensed under LGPL-3.0: you're welcome to use it in any modpack or server, and to fork it, as long as changes to the mod itself stay open source under the same license.

---

Nothing in this world is permanent, but truths like math clearly are. I hope you see the order of our universe and realize its creator is intentional. He desires a relationship with you. Jesus loves you, died for you, and lives again that you can live again free from the chains of evil. He has transformed my life, I pray He transforms yours. God bless!
