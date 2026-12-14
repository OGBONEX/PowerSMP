# PowerSMP test and release checklist

Target: Paper 1.21.11, Java 21.

## Automated checks

Run `mvn clean package` with JDK 21, or push to GitHub and inspect the **Build PowerSMP** workflow. The workflow checks:

- Java 21 compilation and packaging.
- Paper 1.21.11 startup and plugin enablement.
- The `/powersmp verify` diagnostic command.
- All 24 ability activation IDs and positive cooldown settings.
- The 24 ability scroll recipes, Ability Unlock Core recipe, and reroll token recipe.
- Saved primary/secondary assignments and an active cooldown across two server starts.
- The 24 resource-pack item models and PNG textures.

On a running server, an operator can run `/powersmp verify`. It should report **PASS**.

## Manual in-game test matrix

Use a disposable test world and at least two test accounts. Do not test new plugin builds on a valuable live world without a backup.

### Ability activation

For each ability, assign it with `/powersmp select` or an operator command, activate it, and confirm the expected effect and cooldown message.

- [ ] Momentum
- [ ] Fortune Touch
- [ ] World Breaker
- [ ] Shadow Step
- [ ] Guardian
- [ ] Combo Breaker
- [ ] Ore Sense
- [ ] Lumberjack
- [ ] Harvest Blessing
- [ ] Cataclysm
- [ ] Immortal
- [ ] Time Warp
- [ ] Soul Hunter
- [ ] Critical Master
- [ ] Revenge
- [ ] Shadow Clone
- [ ] Ore Hunter
- [ ] Tree Devourer
- [ ] Treasure Seeker
- [ ] Miner Spirit
- [ ] Infinity
- [ ] Absolute Zero
- [ ] Reality Control
- [ ] Annihilation

Also confirm that slot 1 activates with F / `/ability1`, and slot 2 activates with sneak + right-click / `/ability2`. Check `/swap` and `/powersmp cooldowns`.

### Player data and cooldown persistence

- [ ] Join for the first time and confirm a primary ability is assigned.
- [ ] Rejoin and confirm the assignment is unchanged.
- [ ] Reroll while slot 2 is assigned and confirm the new primary ability is not the same as the secondary ability.
- [ ] Test `/powersmp help` and `/powersmp profile [online-player]` as a player and from console.
- [ ] Unlock slot 2, assign a secondary ability, and confirm both slots remain after reconnecting.
- [ ] Activate an ability, restart the server while its cooldown is active, and confirm the remaining cooldown is still shown.
- [ ] Wait for the cooldown to expire and confirm the ability becomes ready.
- [ ] Use `/powersmp reset <player>` and confirm both slots, the unlock, and that player's cooldowns are cleared before a new primary ability is assigned.

### Recipes and selection

- [ ] Craft the Ability Unlock Core using the configured 3×3 recipe and use it to unlock slot 2.
- [ ] Craft the Ability Reroll Token and confirm it rerolls the primary ability and is consumed only on success.
- [ ] Craft each of the 24 ability scrolls and confirm each assigns the correct ability to slot 1.
- [ ] Confirm scrolls and selection do not create duplicate assignments when duplicate prevention is enabled.
- [ ] Open every selection category, assign abilities to both slots, and verify the menus prevent moving items into or out of them.
- [ ] Change the core recipe with `/powersmp change core <slot> <material|AIR>`, inspect it with `/powersmp change show`, and confirm the new recipe works.

### Admin commands and permissions

- [ ] A non-operator cannot use admin-only commands such as `give`, `reset`, `core`, `token`, `verify`, or `reload`.
- [ ] An operator can use `/powersmp verify` and receives PASS.
- [ ] While sneaking, place blocks against other blocks and interact with containers; confirm vanilla placement/interactions work. Confirm slot 2 activates with sneak + right-click in the air or `/ability2`.
- [ ] Confirm all 24 custom icons render in the GUI, held scrolls, and inventory after enabling the resource pack and reloading with F3 + T.
- [ ] Test `/powersmp give <player> <ability>` and explicit slot 1 / slot 2 assignment.
- [ ] Confirm slot 2 assignment is rejected until the target has unlocked it.
- [ ] Confirm duplicate assignment to another player is rejected when duplicate prevention is enabled.
- [ ] Test `/powersmp reroll`, `/powersmp reroll <player>`, and `/powersmp reroll @a` with the appropriate permissions.
- [ ] Test `info`, `stats`, `abilities`, `reload`, and tab completion.

## Release gate

A release is ready only when:

1. The latest GitHub Actions workflow is green.
2. `/powersmp verify` reports PASS on the target Paper server.
3. The manual test matrix has been completed on a disposable server.
4. No severe console errors or unexpected gameplay behavior remain.
5. The server world is backed up before deployment.

The CI smoke test does not simulate real player input or multiplayer combat. Those checks must be completed in-game before calling the plugin fully tested.


## Regression checks added
- Confirm `/powersmp fkey` toggles F-key activation off and on, restores vanilla offhand swapping while disabled, and persists after a restart.
- Confirm `/swap` refuses to run when either slot is empty and swaps both assigned abilities when both slots are populated.
- Confirm World Breaker does not apply an invalid velocity when another living entity overlaps the activating player.
