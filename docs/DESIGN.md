# Second Chance: design

By WBMJunior and Claude. Status: design for the first test build (0.1.0), Minecraft 26.4, Fabric and NeoForge. (Release 1.0.0 builds for every 26.x, 26.1.2 to 26.4; see the README.)

This is the 1.21.1 branch. The design is the same, with these changes: there is no locator bar, so `client/MarkerBar` draws the skull on the experience bar from our own packet and `locatorSkull` is its only switch; Trinkets replaces Trinkets Updated on Fabric and Accessories is supported; the graves file uses 1.21.1's saved-data format (`data/second_chance_graves.dat`), which the 26.x version doesn't read.

## What it does, in one paragraph

When you die, everything you carried goes into a grave instead of onto the ground: your inventory, armor, offhand, every modded slot (Curios, Trinkets Updated, Ohmega, Accessories) and anything another mod would have dropped. The grave is your own head, placed where you died. A skull on the locator bar points to your newest unclaimed grave. Right-click the grave to see exactly what you'll get back and where it goes, then press **Claim**. For the first 5 minutes only you can claim it.

## WBMJunior's spec (Dec 14)

1. A skull in the locator bar points to the latest unclaimed death.
2. The grave is the player's head.
3. It saves custom slot information (Curios and other modded slots) so nothing is dropped on the ground.
4. It overrides death saving from other mods, so nothing is duplicated.
5. Right-click the grave to preview what you'll pick up, then confirm.
6. A 5 minute owner lock.

## Parts

### 1. Death capture

The capture runs on the server only, for players only.

**When we capture.** As early as the death is certain, and before any drop happens:

- **NeoForge:** a two-step capture on `LivingDeathEvent`. At HIGHEST priority we take everything out of the player and hold it as a *pending grave*. At LOWEST priority (also receiving cancelled events) we look again: if some mod cancelled the death (a revive item), we put everything back exactly where it was and forget the pending grave. Otherwise we commit it.
- **Fabric:** Fabric API's `ALLOW_DEATH` already runs before `ServerPlayer.die`, so a mixin at the head of `ServerPlayer.die` can capture and commit in one step.

**What we capture**, slot by slot, so items go back where they were:

| Source | How |
|---|---|
| Main inventory, hotbar, armor, offhand | Vanilla `Inventory`, recorded with the slot number |
| Curios (NeoForge) | Read through reflection on Curios' public API, recorded as `curios:<slot type>#<index>` |
| Accessories (both loaders) | Same idea, recorded as `accessories:<slot>#<index>` |
| Trinkets Updated (Fabric) | Same idea, recorded as `trinkets:<group>/<slot>#<index>` |
| Ohmega | Same idea, recorded as `ohmega:<slot>#<index>` |
| Anything else a mod drops at death | Caught during the drop step (below) and recorded as *loose* items |
| Experience | Taken from the player and stored as points |

Modded slot support is reflection-only and optional. If a slot mod isn't installed, or its API changes, that provider switches itself off and logs one line; its items are then still caught by the drop step as loose items, so they stay in the grave, they just don't remember their slot.

**The drop step (the safety net).** After the capture, vanilla still runs its drop code. Anything that still comes out of the player during that step is pulled into the grave as a loose item instead of landing on the ground:

- NeoForge: `LivingDropsEvent` at LOWEST priority. We take every drop and cancel the event.
- Fabric: while the player's `dropAllDeathLoot` runs, a mixin on `ServerLevel.addFreshEntity` takes any item entity that the dying player spawns.

This catches backpack mods, "drop on death" accessory mods and anything we've never heard of. Config: `captureOtherDrops` (on by default).

**Experience.** Default `xp = vanilla`: the grave stores what vanilla would have dropped (7 points per level, at most 100). `xp = all` stores every point you had; `xp = none` leaves vanilla behaviour alone. The player's experience is zeroed at capture so vanilla drops no orbs.

**Curse of Vanishing** items vanish as in vanilla. **Curse of Binding** doesn't matter at death.

**keepInventory on:** we do nothing; vanilla keeps everything.

**Nothing to save** (empty inventory and no experience): no grave.

### 2. Taking over from other death-saving mods

Goal: exactly one copy of every item, and that copy is in our grave.

- **We go first.** Our capture takes items out of their slots before vanilla's drop code and before any other mod's drop handling. A grave or corpse mod that runs later finds empty inventories and has nothing to save or copy.
- **We catch the rest.** Anything another mod still spawns during the drop step comes into our grave (see the safety net).
- **We say so.** On server start we check for known grave and corpse mods (Gravestone, You're in Grave Danger, Forgotten Graves, Corail Tombstone, Corpse, Wraith Waystones Graves and others). If one is installed we log a warning and tell ops when they join: "Second Chance takes items first, so <mod> will find empty inventories. Remove one of them to avoid surprises."
- **Revives stay safe.** On NeoForge the items are taken only after `LivingDeathEvent`, so a mod that looks for a charm in your slots finds it. Items a slot mod throws out during that event are caught and kept with their slot, and go back if the death is cancelled. On Fabric, Fabric API's `ALLOW_DEATH` (the hook revive mods use) runs before our capture.
- **What we can't stop:** a mod that *copies* items at an earlier point without clearing them. That would duplicate with any grave mod. We note it in the README; we don't patch other mods.

### 3. The grave block

A custom block, `second_chance:grave`, that looks exactly like the owner's player head. It reuses vanilla's head model and the owner's skin; no new art. "Grave of <name>" floats above it, drawn like a player's name tag (it faces you and shows faintly through blocks). The name travels to clients in the block's update data, so it needs no extra packet and nothing to clean up.

- **Unbreakable by hand and tools**, like bedrock in survival. The only way to empty it is Claim.
- **Blast resistance like bedrock**, immune to the Wither and the Ender Dragon (block tags), cannot be pushed or pulled by pistons, not flammable, not replaceable by fluids, not holdable by Endermen. Hoppers can't reach it (it isn't a container).
- **No item form.** It never drops anything. Creative pick-block gives the owner's player head.
- **Faces the direction the player was looking.**
- **The block only points at the record.** The items live in the grave record (part 4), not in the block. If the block is ever removed some other way (creative breaking, `/setblock`, a mod that ignores unbreakable blocks), the record survives, the locator still points to it, and an op can put the block back with `/secondchance restore`.

### 4. Grave records (the source of truth)

All graves of a world live in one saved file (`data/second_chance_graves.dat` in the overworld). Each record holds:

- grave id, owner (UUID and name, plus their skin profile), dimension, position, facing
- death time (game time) and the time the owner lock ends
- the captured stacks, each with where it came from (vanilla slot number, modded slot id, or loose)
- stored experience points
- whether the block is still in the world

Why a saved file and not the block: the locator bar needs grave positions while the chunk is unloaded, records survive any kind of block removal, multiple deaths are just more records, and admin commands can list and restore graves from anywhere.

**Server restarts:** the file is saved with the world; nothing is lost. The owner lock is measured in game time, so it doesn't run down while the server is off.

**Unloaded chunks:** placing a grave happens while the player stands there, so the chunk is loaded. A void death uses the column the player fell down, which is loaded too.

### 5. Where the grave goes

Start at the block where the player died, then:

1. **Void deaths** (below the world's minimum height): stay in the column the player fell down. If there is ground anywhere below, the grave goes on top of it; if there is nothing (the End away from the islands), it goes at the lowest block of the world, right under the fall. Only if that column isn't loaded does it fall back to the End platform or the world spawn.
2. **Above the build limit** (rare, e.g. flying with elytra): clamp down into the world.
3. **Search** outwards from that spot for the nearest position that is air or a replaceable plant/snow layer, not another grave, inside the world border and the build height. Dry spots win over spots in water or lava; spots in lava are used only when nothing else is near.
4. Search distance grows in steps: 4, 8, 16, then 32 blocks. That almost always finds air.
5. **No valid spot at all:** the record is kept with no block (a "virtual grave"). The locator still points at it, and the owner can run `/secondchance claim` within 4 blocks of the spot to open the same preview.

Lava deaths: the grave goes on the nearest dry spot within reach, so you don't have to swim in lava for it. The grave block can't burn anyway.

### 6. The locator bar skull

Minecraft 26.x has the locator bar, fed by tracked waypoints. For each player we send **one** extra waypoint: their newest unclaimed grave **in the dimension they're in**, drawn with our own waypoint style (`second_chance:grave`, a small skull drawn for this mod).

- Sent on death (after respawn), login, dimension change, and when a grave is claimed (then it moves to the next newest grave, if any).
- Only the owner sees their skull.
- If the newest grave is in another dimension, no skull is shown; the respawn message says where it is.
- Follows vanilla's `locatorBar` game rule: if the bar is off, nothing shows.

Also on respawn: a chat line, "Your things are safe in a grave at x, y, z in the Overworld."

The waypoint code is a small reusable piece (`PrivateWaypoints`: send, move or remove one marker for one player, with any style), so a later mod idea (Companions) can reuse it.

### 7. Preview and claim

Right-clicking the grave opens a preview screen:

- The top grid shows every stored item (armor, offhand, hotbar, inventory, modded slots, loose items), 54 per page, with **< >** buttons when there's more. The items can't be taken from this grid.
- Below it is the claimer's own inventory, so they can make room before claiming.
- A line shows what will happen: how many stacks go back to their own slot, how many go into free inventory space, how many stay behind for lack of room, and the experience stored. It updates as they move things around.
- **Claim** gives everything back:
  1. each stack goes to its original slot if that slot is empty (and for armor and modded slots, the item still fits there);
  2. otherwise into free inventory space;
  3. anything left over **stays in the grave**, never on the ground, and the player is told.
  4. experience is added.
- If everything was taken, the grave block disappears and the record is closed.

**Owner lock:** for 5 minutes (game time, configurable) after death only the owner can open and claim the grave. Anyone else gets "This grave belongs to Steve. It unlocks in 3:12." After that anyone can claim it. Ops can always look (preview only) with `/secondchance open <player> [n]`.

**Safety:** the preview grid is a copy, and its slots refuse every way of taking items (click, shift-click, number keys, drop, double-click collect). Claim works only while the player is next to the grave, the grave is unclaimed and the lock allows it. Two players with the preview open: the first Claim wins and the other's screen closes.

### 8. Commands

- `/secondchance list [player]`: graves with id, owner, place, age, item count (ops; players can list their own).
- `/secondchance claim [n]`: with no number, open your grave that has no block, or one within 4 blocks. With a number from `/secondchance list`, open your grave with that number: from anywhere if it has no block, within 8 blocks if it has one.
- `/secondchance restore <id>`: put a missing grave block back (ops).

### 9. Config (`config/second-chance.properties`)

| Key | Default | Meaning |
|---|---|---|
| `ownerLockSeconds` | 300 | Owner-only time after death |
| `xp` | `vanilla` | `vanilla`, `all` or `none` |
| `captureOtherDrops` | `true` | Pull other mods' death drops into the grave |
| `modSlots` | `true` | Curios/Trinkets/Ohmega/Accessories slot memory |
| `searchRadius` | 32 | Largest search distance for a free spot |
| `locatorSkull` | `true` | Show the skull on the locator bar |

### 10. Edge cases, collected

| Case | Behaviour |
|---|---|
| Void death | Same column: on the ground below, else the world's lowest block |
| Lava death | Nearest dry spot; lava only as last resort |
| No valid block | Virtual grave, claim by command near the spot |
| Explosions, Wither, Dragon, pistons, fluids, Endermen, fire | Grave unaffected |
| Block removed by creative/commands/other mods | Record survives; `/secondchance restore` |
| keepInventory | No grave, vanilla keeps items |
| Death cancelled by another mod | NeoForge: items put back. Fabric: revive hooks run before us |
| Server restart | Records saved with the world; lock in game time |
| Multiple deaths | One grave per death; locator shows the newest unclaimed |
| Dying on your own grave | Search skips existing graves |
| Chunk unloaded | Records live in a saved file; placement loads the chunk |
| Inventory full when claiming | Leftovers stay in the grave |
| Claiming or restoring while on the death screen | Refused until the player respawns, since items given to a dead player are lost |
| Another mod throws during the death | The items taken so far still go into a grave (or back to a player who is still alive) |
| A slot mod throws while its slot is emptied or refilled | The slot is checked afterwards, so the item is never both in the slot and in the grave or inventory |
| Slot mod removed between death and claim | Item goes to free inventory space |
| Another grave mod installed | We capture first; warning to ops |
| Two players claiming at once | Server-side, first wins |
| Empty death | No grave |
| Curse of Vanishing | Destroyed as vanilla |

### 11. Testing plan

- **GameTests on both loaders** (headless): capture fills a grave and empties the player; claim restores slots; full inventory leaves leftovers in the grave; owner lock blocks others and expires; explosion and piston leave the grave; void death lands in the column of the fall (on ground, or at the bottom of an empty column, including the End); keepInventory makes no grave; the grave carries the owner's name label, and it survives the trip to the client; a drop spawned by "another mod" during the drop step ends up in the grave; a cancelled death (NeoForge) restores items; a lava death puts the grave on dry land above the lava; nothing goes to a player on the death screen; items in the 2x2 crafting grid go to the grave; two deaths on one block make two graves; another mod throwing in the middle of a death still leaves the items in a grave; a slot mod that throws while its slot is emptied or refilled can't make a copy; every change to a grave marks the saved file for saving.
- **Client check under Xvfb:** the head renders with "Grave of <name>" above it, the preview opens, the skull shows on the locator bar (screenshots).
- **Curios/Accessories on 26.4:** test with the real mods if their 26.4 builds exist and can be downloaded here.
- WBMJunior tries the jars before anything goes public (it has UI).

## Out of scope for 0.1

- Partial keep-inventory (keep hotbar/armor)
- Despawn blinking (that's Clarity's job)
- A hook into SUC's `/back`
- 1.21.1 builds
