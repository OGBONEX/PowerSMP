# Power SMP

Paper 1.21.11 plugin (Java 21) with a Minecraft Java resource-pack source.

## Build
Run `mvn clean package` with JDK 21 and Maven. Output: `target/PowerSMP-1.0.0.jar`. Copy the JAR into your server's `plugins` directory.

## Implemented features
- **24 abilities** across PvP, Grinding and Overpowered categories.
- Random first-join assignment with duplicate prevention.
- Ability information GUI and interactive ability-selection GUI: `/powersmp select`.
- Individual cooldowns persist across server restarts; check remaining time with `/powersmp cooldowns`.
- F-key activation for slot 1 (toggle per player with `/powersmp fkey` to restore normal offhand swapping), sneak + right-click in the air for slot 2, `/ability1`, `/ability2`, and `/swap`. Sneak-right-clicking a block is left to vanilla interactions and block placement.
- `/swap` now requires both slots to contain valid abilities, preventing an empty secondary slot from moving the primary ability unexpectedly.
- Ability menus block both clicks and inventory-drag interactions to prevent item movement exploits; temporary selection state is cleared when players leave.
- `/powersmp stats` displays your current ability slots. `/powersmp fkey` toggles F-key activation per player; the preference persists across restarts. `/powersmp profile [online-player]` shows a player’s assigned abilities and secondary-slot unlock status; `/powersmp help` lists player and admin commands.
- Craftable Ability Unlock Core to unlock slot two.
- Craftable Ability Reroll Token: right-click to reroll your primary ability.
- **24 ability-specific scroll recipes**: craft with paper, an amethyst shard and the ability's unique catalyst; right-click to assign it to your primary slot. Duplicate prevention is respected.
- **24 unique ability textures/models**; the selection GUI, ability slots and scrolls display their matching icon. Textures are registered in the Minecraft 1.21.11 `items` atlas.
- Admin commands: `/powersmp help`, `profile [online-player]`, `abilities`, `select`, `stats`, `cooldowns`, `verify`, `reroll [player|@a]`, `give <player> <ability> [1|2]`, `reset <player>`, `info`, `reload`, `core`, and `token`.
- `/powersmp verify` checks all 24 registered abilities and activation handlers, ability scroll recipes, core/token recipes, saved assignments, duplicate assignments, and active cooldown records.
- `/powersmp give <player> <ability> [1|2]` validates duplicate assignments and slot unlocks; without a slot, it fills the primary slot first and then the secondary slot. `/powersmp reset <player>` clears their abilities, slot unlock, and cooldowns before assigning a fresh primary ability.
- Unlock Core recipe editor: `/powersmp change core <slot 1-9> <material|AIR>`; view with `/powersmp change show`.
- Optional resource-pack delivery on join. Configure `settings.resource-pack.enabled`, `url`, and `sha1` in `plugins/PowerSMP/config.yml`.

## Automatic updates

PowerSMP checks the latest published GitHub Release at startup. If a newer stable release is available, it downloads the matching `PowerSMP-<version>.jar` asset, verifies the SHA-256 digest and plugin identity, and places it in the server's `plugins/update/` folder. Paper applies it on the next full server restart; the plugin never replaces its own running JAR. Automatic updates can be disabled with `updates.enabled: false` in `plugins/PowerSMP/config.yml`. Releases are published by pushing a version tag such as `v1.0.1`; the tag, Maven version, and `plugin.yml` version must match. For a private repository, provide a read-only GitHub token in the server environment variable `POWERSMP_GITHUB_TOKEN` (do not put tokens in the config or share them in chat).

## Resource pack
Zip the *contents* of `resourcepack/` so `pack.mcmeta` is at the ZIP root. Host the ZIP over HTTPS and put its direct download URL and SHA-1 in the plugin config. Pack source includes unique models and textures for all 24 abilities, plus the three category icons.

## Build validation
A GitHub Actions workflow builds with Java 21 and Maven on pushes and pull requests. It also starts Paper 1.21.11 twice, runs `/powersmp verify`, and checks that fixture player assignments and an active cooldown survive a server restart. This is an automated startup/persistence smoke test; it does not replace a full multiplayer gameplay test. See [TESTING.md](TESTING.md) for the in-game release checklist.
