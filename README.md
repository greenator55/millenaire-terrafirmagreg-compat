# Millénaire: TerraFirmaGreg Compat

<img src="logo/logo.png" width="200" alt="A timber-framed village house and a field of grain on layered rock">

An add-on for [Millénaire](https://millenaire.org) that makes its villages live by TerraFirmaCraft's rules, built for the
TerraFirmaGreg-Modern modpack.

Millénaire's villagers think in vanilla Minecraft terms, but TerraFirmaGreg removes most vanilla items. This add-on translates between the
two, so villages farm, mine, build and trade with TerraFirmaCraft's own blocks and items. It adds no vanilla items back and changes no
TerraFirmaGreg files.

**This is an unofficial add-on.** It is not made or endorsed by the Millénaire, TerraFirmaCraft or TerraFirmaGreg teams. Please report
problems with it here, not to them.

## What it does

- **Farming:** farmers sow the TerraFirmaCraft crop that suits the climate, and wait when nothing would grow.
- **Animals:** villages keep TerraFirmaCraft livestock, with feeding, familiarity, breeding pairs and old age.
- **Building:** walls that would slide under TerraFirmaCraft's physics use blocks that hold, and buildings cost what they are made of.
- **Fighting:** guards, bandits and workers fight with TerraFirmaCraft weapons, which hit as hard as they do for anyone else. Soldiers still
  take better weapons from their village's shops.
- **Trading:** shops deal in TerraFirmaCraft goods, and food keeps its age when it is bought or sold.
- **Self-sufficient villages:** household villagers gather or make building materials that nobody in the village produces, and only while a
  building project needs them.

It also works around a few bugs in Millénaire 9.1.1, listed in [MILLENAIRE-BUGS.md](MILLENAIRE-BUGS.md).

## What you need

- Minecraft 1.20.1 with Forge 47
- Millénaire **9.1.1** for 1.20.1 exactly, from [millenaire.org](https://www.millenaire.org/downloads): CurseForge only has the version for
  1.21.1. Other versions are refused, because the add-on hooks into its code
- TerraFirmaGreg-Modern (tested with 0.13.21)

Put `tfc-villages.jar` in the `mods` folder next to Millénaire. Villages appear as you explore, at least 250 blocks from the world spawn.

It has only been tested inside TerraFirmaGreg-Modern. TerraFirmaCraft on its own will not work properly, because some of the goods come from
other mods in that pack.

## Known limits

- Raids, diplomacy, bandits against a player, quest enemies and raids ordered from a player's own village were tested on a test server with a
  simulated player. Full quest lines, several players at once, and play beyond about 26 in-game days have not been tested.
- Some materials a village lacks, such as iron, are made at a villager's home without TerraFirmaCraft's metalworking.
- See [DESIGN.md](DESIGN.md) for how it works and how it was tested.

## Building it

There is no Gradle project yet. `tools/build.sh` compiles against Minecraft, Forge, Millénaire and TerraFirmaCraft files that you must
supply yourself, because they may not be shared here. Copy `tools/local.env.example` to `tools/local.env` and fill in where they are.

## Licence

The add-on's own code and data are under the [MIT licence](LICENSE). Millénaire, TerraFirmaCraft and TerraFirmaGreg belong to their authors
and are not included.
