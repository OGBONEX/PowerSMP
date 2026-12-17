# Power SMP

Paper 1.21.11 plugin (Java 21) with a Minecraft Java resource-pack source.

## Build
Run `mvn clean package` with JDK 21 and Maven. Output: `target/PowerSMP-1.0.1.jar` (check `pom.xml` for the current version). Copy the JAR into your server's `plugins` directory.

## Implemented features
- **25 abilities** across PvP, Grinding and Overpowered categories.
- Random first-join assignment with duplicate prevention.
- Ability information GUI and interactive ability-selection GUI: `/powersmp select`.
- Individual cooldowns persist across server restarts; check remaining time with `/powersmp cooldowns`.
- Sneak + F activates the currently active ability; F alone keeps vanilla offhand swapping. `/swap` switches between the equipped slots without changing their assignments. `/ability1` and `/ability2` can activate a specific slot directly.
- `/swap` now requires both slots to contain valid abilities, preventing an empty secondary slot from moving the primary ability unexpectedly.
- Ability menus block both clicks and inventory-drag interactions to prevent item movement exploits; temporary selection state is cleared when players leave.
- `/powersmp stats` displays your current ability slots. `/powersmp profile [online-player]` shows a player's unlocked abilities and slot status; `/powersmp help` lists player and admin commands.
- Craftable Ability Unlock Core to unlock slot two.
- Craftable Ability Reroll Token: right-click to choose another ability you already own for your primary slot.
- Craftable Cooldown Reset Crystal: right-click to clear the cooldown of your currently active ability.
- **25 ability-specific scroll recipes**: craft with paper, an amethyst shard and the ability's unique catalyst; right-click to permanently unlock that ability through the roulette. Duplicate assignments are blocked when configured.
- The resource pack includes custom ability item models and icon textures, plus category icons and a custom HUD font. Arena Lock currently reuses the Annihilation texture.
- Admin commands: `/powersmp help`, `profile [online-player]`, `abilities`, `select`, `stats`, `cooldowns`, `verify`, `reroll [player|@a]`, `give <player> <ability|token>`, `reset <player>`, `info`, `reload`, `core`, `token`, and `change`.
- `/powersmp verify` checks all 25 registered abilities and activation handlers, scroll recipes, core/token/crystal recipes, saved assignments, duplicate assignments, and active cooldown records.
- `/powersmp give <player> <ability|token>` awards an ability through the roulette or gives a reroll token. `/powersmp reset <player>` clears their abilities, slot unlock, and cooldowns before assigning a fresh primary ability.
- Unlock Core recipe editor: `/powersmp change core <slot 1-9> <material|AIR>`; view with `/powersmp change show`.
- Optional resource-pack delivery on join. Configure `settings.resource-pack.enabled`, `url`, and `sha1` in `plugins/PowerSMP/config.yml`.

## Automatic updates

PowerSMP checks the latest published GitHub Release at startup. If a newer stable release is available, it downloads the matching `PowerSMP-<version>.jar` asset, verifies the SHA-256 digest and plugin identity, and places it in the server's `plugins/update/` folder. Paper applies it on the next full server restart; the plugin never replaces its own running JAR. Automatic updates can be disabled with `updates.enabled: false` in `plugins/PowerSMP/config.yml`. Releases are published by pushing a version tag such as `v1.0.1`; the tag, Maven version, and `plugin.yml` version must match. For a private repository, provide a read-only GitHub token in the server environment variable `POWERSMP_GITHUB_TOKEN` (do not put tokens in the config or share them in chat).

## Resource pack
The GitHub Actions workflow packages the contents of `resourcepack/` into `PowerSMP-resourcepack.zip` with `pack.mcmeta` at the ZIP root. The build also validates all 25 ability item models and PNG textures. Download the `PowerSMP-resourcepack` artifact from a successful Actions run, or use the ZIP attached to a tagged GitHub Release. Host the ZIP over HTTPS and put its direct download URL and SHA-1 in the plugin config. The optional join prompt is controlled by `settings.resource-pack.enabled`.

## Build validation
A GitHub Actions workflow builds with Java 21 and Maven on pushes and pull requests. It also starts Paper 1.21.11 twice, runs `/powersmp verify`, and checks that fixture player assignments and an active cooldown survive a server restart. This is an automated startup/persistence smoke test; it does not replace a full multiplayer gameplay test. See [TESTING.md](TESTING.md) for the in-game release checklist.
