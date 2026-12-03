# Power SMP

An original Minecraft SMP plugin for **Paper 1.21.11**, built with Java 21 and Maven. The repository contains both the server plugin and its matching resource-pack source.

## Project layout

- `src/main/java` — Paper plugin source.
- `src/main/resources` — plugin metadata and configuration.
- `resourcepack/` — resource-pack source, custom item models, and PNG ability-category icons.

## Build the plugin

Install JDK 21 and Maven 3.9+, then run from the repository root:

```bash
mvn clean package
```

The plugin JAR will be created in `target/PowerSMP-1.0.0.jar`. Put that JAR in the Paper server's `plugins` folder and restart the server.

## Resource pack

The resource pack is in `resourcepack/`. Zip the **contents** of that folder (so `pack.mcmeta` is at the ZIP root), then host the ZIP and set the URL and SHA-1 in `plugins/PowerSMP/config.yml` under `settings.resource-pack`. Automatic pack delivery is not wired up yet.

The pack uses resource-pack format 75 for Java 1.21.11. See the [pack format reference](https://minecraft.wiki/w/Pack_format). The current textures are starter category icons; individual ability artwork will be added as the ability catalogue is finalized.

## Current implementation

- First-join random assignment from the initial ability registry.
- Duplicate prevention checks saved player assignments, including offline players.
- First-slot activation with the offhand key and `/ability1`.
- Second-slot activation with sneak + right-click and `/ability2`.
- `/swap` swaps unlocked ability slots.
- `/powersmp` opens the ability-slot GUI.
- `/powersmp reroll`, `/powersmp reroll <player>`, and `/powersmp reroll @a`.
- `/powersmp give <player> <ability>`, `/powersmp info <player>`, and `/powersmp reload`.
- Craftable Ability Unlock Core: 3x3 recipe (Emerald Block / Nether Star / Diamond Block pattern); right-click it to unlock and fill slot two.
- Resource-pack item models and three original pixel-art category textures.

## Important development status

This is the first implementation milestone, not a finished release. Build and test it on a Paper 1.21.11 test server before using it on a live world. The recipe editor behind `/powersmp change`, per-ability crafting recipes, full ability catalogue, custom GUI artwork, automatic resource-pack hosting/delivery, and expanded cooldown/configuration handling are still to be implemented.
