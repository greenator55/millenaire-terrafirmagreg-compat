# Millénaire: TerraFirmaGreg Compat: design

A Millénaire add-on in one jar. It ships no Millénaire files: its changes to shops, prices and quests are a list of small edits
(`patch.json`, written by `tools/mkpatch.py`) that is applied as each file is read.
TerraFirmaGreg's files are not edited, and no scripts go into its folders.

## Rules it must keep

1. No item on TerraFirmaGreg's delete list may reach a player, a village chest or a villager.
2. No vanilla block on that list may be placed by a village.
3. Nothing a village builds may slide or collapse under TFC physics.
4. Villages may not become a way around TFC (fresh food from rotten, cheap metal, free ore).
5. No new recipes for the player. Villager-only work stays inside Millénaire.

## How it works

Millénaire keeps its vanilla vocabulary internally. The add-on translates at its edges.

| Edge | Hook | What changes |
|---|---|---|
| Data files (trades, jobs, villagers, quests) | `Resource.open()` for `.json` | Item and block ids become TFC ids as each file is read |
| Building costs | result of `BuildingCostCalculator.computeCost` | Cost items become TFC items |
| Vanilla items named in code | bytecode pass: `Items.X` | Swapped for the TFC item |
| Reading terrain | bytecode pass: `state.is(Block)`, `state.getBlock()` | TFC soil, sand, gravel and rock count as their vanilla equivalents |
| Placing blocks | bytecode pass: `setBlock`; `MockBlockProcessor`; `applyFacingGuess` | Vanilla blocks become TFC blocks, with soil matched to the location |
| Village storage | `BuildingInventory` count/remove | Any rock's cobble counts as cobble; rotten food does not count |
| Trading | `TradeGood.matchesItem`, `TradeMenu` | Rotten food is refused |
| Farming | `PlantingHandler`, `HarvestingHandler` | TFC farmland, climate check before planting, TFC yields |
| Trees | `SaplingPlantingHandler`, `ChoppingHandler` | TFC saplings and logs |
| Cooking | `JsonTranslate.workshop` | Furnace jobs become workshop jobs that use fuel, so no recipe is added for players |
| Crop families | `Harvests` | Farmers sow the TFC crop that suits the climate (wheat, barley, rye, oat, maize; carrot, onion, beet; potato, cabbage, garlic). Each stays what it is in stores, trades and bread |
| Livestock | `Livestock` | TFC animals with sexes, ages, feeding and familiarity. Old animals are slaughtered first, never the last male or female, and a pen missing one sex counts as one short |
| Loose earth | `Earthworks` | Blueprint earth that TFC would let slide becomes mud brick, or peat under a plant. Each upgrade is judged together with the stages under it |
| Building prices | `pay` in `map.json` | A building costs the block it is really made of, so stone walls cost TFC stone bricks |

## Known differences from normal Millénaire

- Crops take TFC time to ripen and dead crops are resown. With nothing suitable to sow, farmers wait.
- Walls that were cobblestone use TFC stone bricks, because TFC cobble slides, and cost bricks.
- Lumbermen cut trees from the top, as in Millénaire.
- Food a villager carries is counted without its age, so it is fresh when stored.
- All grain seed is pooled as wheat seed.
- Household villagers gather or make building materials that nobody in the village produces (`Cottage`, `tools/mkcottage.py`), only while a project is short of that exact item. A specialist who lives there gets a day to do it first.
- A town hall takes whatever is hauled to it, village strays return to their pens at night, and a few villagers now bring home goods they used to keep. See `MILLENAIRE-BUGS.md`.

## How it is tested (`tools/`, `test/`, never shipped)

- `every.py`: builds all 621 designs through every upgrade, nudges each block, lists what falls or is missing.
- `tfcv bench <culture>`: real villagers do each of their jobs once in their real workplaces.
- `trace.py`: for every village type, which needed items nobody there can make, compared with original Millénaire.
- `reachable.py`: works out from the data whether each village type can finish every building by itself.
- `tfcv war`, `fighters`, `plan`, `relation`, `talk`, `drift` (test mod): raids and diplomacy.
- `natural.py`, `cultures.py`, `winter.py`: full days, hands off. `roam.py`: natural generation in new land that is held loaded. `fly.py`: natural generation
  the way a player meets it, with only a moving circle of land loaded (`roam.py` alone missed that no villages appeared in real play).
- `tfcv deliver | trade | eat | grain | audit | files | data`: deliveries, shops, food, and the delete list.
