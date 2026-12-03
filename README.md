# Power SMP

An original Minecraft server plugin for **Paper 1.21.11**, built with Java 21 and Maven. This repository contains the plugin source and matching resource-pack source.

## Build

Install JDK 21 and Maven 3.9+, then run from the repository root:

```bash
mvn clean package
```

The plugin JAR is produced at `target/PowerSMP-1.0.0.jar`. Copy it into the Paper server's `plugins` folder.

## Resource pack

The source pack is in `resourcepack/`. Zip the **contents** of that folder (so `pack.mcmeta` is at the ZIP root). The pack uses format 75 for Java 1.21.11 and includes three 64×64 pixel-art category icons (PvP, Grinding, Overpowered), modern item definitions, and model JSON. The plugin uses the category model as the ability icon in its GUI.

To distribute the pack, host the ZIP and configure its URL and SHA-1 in `plugins/PowerSMP/config.yml`. Automatic server pack delivery is not implemented yet.

## Included gameplay

- Random first-join ability assignment with duplicate prevention across stored player assignments.
- Starter abilities: Momentum (PvP), Fortune Touch (Grinding), and World Breaker (Overpowered).
- F/offhand key and `/ability1` activate slot one.
- Sneak + right-click and `/ability2` activate slot two.
- `/swap` swaps unlocked slots.
- `/powersmp` opens the ability GUI; `/powersmp abilities` lists abilities.
- Admin commands: `/powersmp reroll [player|@a]`, `/powersmp give <player> <ability>`, `/powersmp reset <player>`, `/powersmp info <player>`, and `/powersmp reload`.
- Craftable Ability Unlock Core; right-click it to unlock the second slot.
- Per-ability cooldown tracking.

## Development status

This is an initial playable framework, not a finished public release. The full ability catalogue, per-ability crafting/recipe editor (`/powersmp change`), resource-pack auto-delivery, and extended balance/configuration options remain future work. The code and resource-pack files have been committed, but a JAR has **not** been built or tested in this environment because GitHub/Maven dependency access was unavailable. Run the build command above and test on a Paper 1.21.11 test server before using it on a live world.
