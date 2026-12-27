# Millénaire 9.1.1 (mc 1.20.1): bugs found in the mod itself

Found while testing Millénaire 9.1.1+mc1.20.1 on Forge 47.4.13 inside a large modpack, with an add-on that changes item and block ids.
Every item below comes from Millénaire's own code or data files, not from the add-on. Original Millénaire was **not** run side by side,
so each entry says how it was found:

- **Seen**: it happened in a running world, and the cause was then found in Millénaire's code or data.
- **Read**: found in the code or data files only.

Class names are from the 9.1.1 jar. Line numbers would only match a decompiled copy, so methods are given instead.

## 1. No villages appear for a travelling player (Seen, 1.20.1 version only)

- **What happens:** exploring new land finds no villages at all. In a real single-player world, 8,191 of the 8,374 chunks that had been
  generated had no terrain readings, so no village site was ever judged.
- **Cause:** the chunk load listener in `Millenaire` hands its work to `ChunkLoadTasks.queue`, which always queues a `TickTask`. By the time it
  runs, Forge no longer exposes the chunk that is being loaded (`ChunkHolder.currentlyLoading`), and the chunk's own future is often not
  complete yet. `SiteHunter.onChunkLoad` then gets `null` from `getChunkNow` and returns, and nothing tries again. The 1.21.1 version calls
  `MinecraftServer.execute` instead, which can run the work at once, while the chunk is still exposed. (1.21.1 was read, not run.)
- **Reproduce:** fly in a straight line through new land, then run `/millenaire dev sites`: every candidate stays "not judged yet". Chunks held
  loaded with `/forceload` hide the problem.
- **Fixes that worked:** calling `server.execute(task)` in `ChunkLoadTasks.queue`, as 1.21.1 does, or remembering the chunk when `getChunkNow`
  returns `null` and measuring it a little later. On the same seed and route, empty readings went from 85% to none with either, and villages
  and lone buildings found went from 0 to 5. Neither stalled the server in flights over new land and back over saved land. The add-on uses the
  first, with the second as a backup.

## 2. Villages stop growing for good when someone living in the town hall wants logs (Seen)

- **What happens:** a Byzantine religious village stopped building on day 4 and did nothing until day 8. Its woodcutter's house held
  875 acacia logs. The town hall held 16 and the next building needed 50.
- **Cause:** `GoodAvailabilityHelper.getSinkRequiredGoods` returns only what the building's *residents* want (`required_goods`).
  `GetResourcesForShopsGoal` and `DeliverResourcesToShopGoal` treat that as the building's whole demand, so nothing more is hauled once
  the stock reaches it. Construction needs are ignored. If no resident wants the item, demand is 0, which means "no limit", so most
  villages never show the bug.
- **Affected, from the data:** Byzantine `church` (metropolit: 16 of each log), Seljuk `thmosque`, and the Inuit `council`, `hunterth`,
  `shamanistic` and `tannery`. Japanese `japanesefarmbig` and `sakebrewery` have it for wheat and rice.
- **Reproduce:** let a `byzantines/religiousvillage` grow without trading until it needs more than 16 of one log type.
- **Fix that worked:** return 0 from `getSinkRequiredGoods` when the building is the town hall.

## 3. A raid stands still when an archer cannot see his target (Seen)

- **What happens:** the last bandit of a raid stood outside the town hall and shot at a defender inside. The arrows hit the wall (nine were
  stuck in it), the defenders did not react, and nothing moved for over a minute. The village stays "under attack" and nobody works until the
  raid times out after 23,000 ticks.
- **Cause:** `CombatGoalSupport.shouldHoldAndFire` only checks the distance (5 to 20 blocks), not the line of sight, so the archer never walks on.
  Defenders look for raiders within 5 blocks only.
- **Reproduce:** raid a village with archers (a Norman `banditlair` has three) whose defenders gather inside a building.
- **Fix that worked:** hold and fire only when `hasLineOfSight(target)`. The same stuck raid then ended within 12 seconds.

## 4. Animals are replaced endlessly at pens without a fence (Seen)

- **What happens:** cattle at the Inuit lake wander off and the village keeps adding more. One village had 36 cows after about two weeks.
- **Cause:** `VillageEnvironmentHelper.updatePens` counts animals only within 15 blocks of the building and tops the pen up when some
  are missing. `SlaughterHandler` also only picks animals within 15 blocks, so strays are never removed.
- **Affected, from the blueprints:** Inuit `lake_a` and `bison_a` have cow spawn points and no fence or wall.
- **Reproduce:** stay near an Inuit village with a `lake` for several nights and count the cows around it.
- **Note:** seen with modded cows, which may wander differently from vanilla ones.
- **Fix that worked:** each animal remembers its pen, and strays within 64 blocks are moved back at night.

## 5. Four foods are misspelt in the villager settings, so they do nothing (Read)

- **Where:** `villager_config/default.json` and `muslimrules.json`.
- **Cause:** the ids do not exist, and unknown ids are skipped.

| In the settings | Real item id |
|---|---|
| `millenaire:inuit_bear_stew` | `millenaire:inuitbearstew` |
| `millenaire:inuit_meaty_stew` | `millenaire:inuitmeatystew` |
| `millenaire:inuit_potato_stew` | `millenaire:inuitpotatostew` |
| `millenaire:olive_oil` | `millenaire:oliveoil` |

- **Effect:** Inuit stews never help children grow or raise the chance of a birth, and olive oil never helps births.

## 6. Mayan buildings need a statue that nobody can make (Read)

- `craft_mayanstatue` makes `millenaire:mayan_statue` (the block).
- Mayan buildings cost `millenaire:wall_mayan_statue` (the wall decoration). No job makes it, in all 4 Mayan village types.
- The Indian version is right: `craft_indianstatue` makes `millenaire:wall_indian_statue`.

## 7. Some villagers collect goods and never put them down (Seen for the first, Read for the rest)

They have a job that gathers the item, but it is not in `bring_back_home_goods` and no shop they deliver to accepts it.

| Culture | Villager | Item stuck in their inventory |
|---|---|---|
| Seljuk | `turk_peasant` | mud bricks (72 seen while the village waited for 5), wheat |
| Seljuk | `turk_stonecrafter` | mud bricks |
| Seljuk | `turk_headfarmer` | olives |
| Seljuk | `turk_richwoman` | yellow, light blue and red dye |
| Seljuk | `turk_shepherd` | bones |
| Seljuk | `turk_richpeasantwife` | cotton she does not use herself |
| Indian | `peasantwife`, `adivasipeasant` | feathers, eggs |
| Japanese | `peasant` | feathers, eggs |
| Japanese | `peasantwife` | ikayaki, ink sacs |
| Japanese | `loneminer` | gravel |
| Norman | `herbalist` | light blue and yellow dye |
| Inuit | `inuit_lonefisherman` | cod |

## 8. Byzantine church removes its own bookshelves (Seen)

- `church_a_warehouse_a` places 8 bookshelves. The church's last upgrade, `church_a_13`, covers the same spots with air, so they vanish.
- Seen in two separate worlds, always the same 8 blocks.

## 9. Torches vanish when a building is placed all at once (Seen)

- **What happens:** 12 torches are missing from each Byzantine `birchtower` and `jungletower`, and about 50 from the Mayan `questpyramid`.
- **Likely cause (not confirmed):** a "guess the wall" torch marker is first placed as a floor torch. `StructureTemplate.placeInWorld`
  then removes it for having no floor, before `BuildingPlacer.applyFacingGuess` can turn it into a wall torch.

## 10. Fittings with nothing holding them up (Read, minor)

In 249 building designs, at least one torch, wall torch or ladder has no block to hold it in the finished blueprint. They stay until a
neighbouring block changes, then drop.

## Possibly intended: materials no villager can make

These may be left to the player or merchants on purpose, but without trade they stop a village from ever finishing. By calculation from
the data files, none of the 47 non-lone village types can complete all of its buildings alone. Examples:

- **Japanese (all 5 types):** the first quarry costs stone, and nobody in a new village can make stone. Iron and white wool are never made.
- **Seljuk (all 8 types):** spruce logs are needed, but no Seljuk grove has spruce.
- **Norman (10 of 12 types):** iron ingots and bookshelves.
- **Byzantine (all 4 types):** cauldrons. `craft_cauldron` needs a building with the `forge` tag.
