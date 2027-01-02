# Game knowledge

Reference for new tests and later for the brain. Collected in December 2026 from minecraft.wiki and building
forums, in our own words. **We play 1.21.1**; the sources often describe newer versions.
Anything marked (?) should first be tested in the lab. More at `python3 scripts/research.py suche "…"`.

## Light and monsters

- In the overworld monsters spawn only at block light 0 and low skylight. Spawners and phantoms are exceptions.
- In the Nether light barely helps: piglins and blazes spawn up to light 11, skeletons up to 7, ghasts always.
- Torch 14, lantern and glowstone 15. Light drops by 1 per block. Nothing spawns on lower slabs and glass.
- In a corridor, one torch every 10 to 12 blocks. Always place on the left while walking in; the right side leads back.

## Endermen (1.21.1, read in the game code, 29.12.2026)

- **Staring:** the server takes the player's rotation and the line from his eyes to the enderman's eyes (2.55 above
  its feet). Staring if the dot product is above `1 - 0.025 / distance` and the line of sight is free (about 13
  degrees at 1 block, 4 at 10, 1.6 at 64). A carved pumpkin on the head exempts.
- It gets angry only if the stare still holds after a short warm-up (5 ticks).
- **Which rotation counts:** the pitch of the last packet, but the head yaw, which follows one tick later.
  `PlayerInteractItemC2SPacket` (bucket, bow, pearl) sets the server's rotation too. Attacking carries none.
- A calm enderman teleports away in daylight and rain or water; in peaceful it is removed.
- **Size and health:** 0.6 wide, 2.9 tall (eyes 2.55), 40 health. It does not fit under a roof 2 blocks high.
- **Its hit:** 7 damage (easy 4.5, normal 7, hard 10.5), once a second. A mob reaches its hitbox widened by 0.83 to
  the sides, so it hits a player (0.6 wide) whose centre is less than 1.43 from its own in x **and** z, and only
  with line of sight. Under a roof its centre stays 0.3 outside the edge: a 3x3 roof centred on the player (edge
  1.5) is safe on all sides, a player at the edge of the roof is hit.
- **Your hit:** reach 3.0 from the eyes to its hitbox (the server allows 1 more), so the legs are in reach from
  the middle of that roof.
- **Teleports:** always on a projectile, in water or rain, in daylight under open sky. A melee hit by a player
  does not make it teleport. One that hunts you teleports to you from more than 16 blocks, and away if you stare
  at it from less than 4.
- **Anger:** while its target is a living player the anger time does not count down. The client only sees that it
  is angry, not at whom. `AngryAt` plus `AngerTime` as NBT on summon make it angry.
- **Drop:** 0 or 1 ender pearl, 50 % each without looting (loot table `entities/enderman.json`); looting adds up to
  1 per level.

## Piglin bartering (1.21.1, read in the game data and code, 29.12.2026)

- **Loot** (`loot_table/gameplay/piglin_bartering.json`): one entry per ingot, ender pearls have weight 10 of 459
  (2.18 %) and come as 2 to 4. About 46 ingots per hit; potions, iron boots and books (8.5 %) do not stack.
- **Time:** a piglin admires one ingot for 119 ticks (6 s), then throws the result towards the nearest visible player.
  Adults only; a piglin that is admiring or was hit by a player in the last 400 ticks takes none.
- **Gold armour:** any worn piece is enough. Without it they attack; they drop that target once a piece is on.
- **Anger:** besides being hit, mining or opening `guarded_by_piglins` blocks (gold blocks and ores, chests, barrels,
  shulker boxes) angers idle piglins within 16 blocks, gold armour or not.
- **Babies** do not barter.
- **Overworld:** after more than 300 ticks a piglin turns into a zombified piglin, unless `IsImmuneToZombification`.
- Iron boots from bartering would replace golden boots as "better armour": the armor guard keeps gold on (E7.2).

## Mining

| Ore | Best height |
|---|---|
| Coal | 95 |
| Copper | 48 |
| Iron | 16, in mountains 232 |
| Lapis | 0 |
| Gold | -16 |
| Redstone | -58 |
| **Diamond** | -58, safer to mine at **-54**: below are caves full of lava |
| Emerald | 232, only in mountains |
| Ancient debris (Nether) | 15 |

- Never dig straight down, use stairs.
- Digging up: gravel, sand, water and lava above come down on you. Go around them. Without a pickaxe it works by hand too,
  only slowly (guides: Sportskeeda, wikiHow; checked December 2026). In our lab 24 blocks of stone took 3 to 4 minutes.
- Pickaxe uses (blocks until it breaks): wood 59, gold 32, stone 131, iron 250, diamond 1561, netherite 2031.
  (minecraft.wiki, Pickaxe; checked December 2026)
- Main tunnel with side tunnels. 5 to 6 blocks of wall in between give the most per block mined.
- Sand and gravel fall. Do not stand underneath.
- Emergency kit: water bucket, cobblestone to plug holes, food, shield.
- Fortune III yields about 2.2 diamonds instead of 1 on average. Fortune and Silk Touch do not go together.

## Water and drowning

- Under water the air supply lasts 15 seconds (300 ticks). After that the player takes 2 damage per second.
  (minecraft.wiki, Damage: Drowning; checked December 2026)
- Air refills at once when the head is out of the water; holding jump swims up.
- Sneaking in water sinks. In the lab 28 blocks down, three blocks of digging and closing the hole cost no health with a diamond
  pickaxe (E8.6, `body/lab/sea.py`), January 2027. Once the hole is closed, the water left in it drains.
- Measured 28 blocks down: sinking about 4.4 blocks per second, swimming up about 3.4. Down and up again take about 15 s, all
  the air there is, so time lost at the bottom costs health on the way up (E8.6, January 2027).

## Chests

- A solid block directly above keeps a chest shut (`ChestBlock.isChestBlocked`). Lab: U7.18, January 2027.

## Swarms

- Zombies and piglins without a crossbow only hit at their own height: three blocks up they cannot reach the player. In the lab
  16 zombified piglins cost diamond armor with a gold helmet about 3 health per second (U2.6, January 2027).

## Fire

- Standing in a fire block deals contact damage but does not set the player on fire (`Fire` stays 0);
  lava sets `Fire` ticks. Measured in the lab, U11.2 (`body/lab/fire.py`), December 2026.
- Water ends burning at once, whether by pouring a bucket at the feet or walking into it (U11.2).
- Fall damage is the depth minus 3, so 23 blocks kill at full health. Landing in water costs nothing (U11.3).

## Armor

Defense points per piece (helmet / chestplate / leggings / boots), Java 1.21.1:

| Material | Helmet | Chestplate | Leggings | Boots | Full set |
|---|---|---|---|---|---|
| Leather | 1 | 3 | 2 | 1 | 7 |
| Golden | 2 | 5 | 3 | 1 | 11 |
| Chainmail | 2 | 5 | 4 | 1 | 12 |
| Iron | 2 | 6 | 5 | 2 | 15 |
| Diamond | 3 | 8 | 6 | 3 | 20 |
| Netherite | 3 | 8 | 6 | 3 | 20 (toughness 3 each) |

Turtle shell helmet has 2. An elytra sits in the chest slot and gives no armor points (U12.2).

## Path to the dragon

Wood, stone, iron (bucket, shield, armor), bed, food, diamond, Nether (blaze rods, pearls), eyes of ender,
stronghold, crystals, dragon.

- 1 block in the Nether is 8 in the overworld.
- End portal: 12 frames in a 5x5 ring without the corners. Each frame has a `facing`, and all 12 must face inward (the three on the north side face south); only then does the twelfth eye of ender turn the inner 3x3 into portal blocks that take the player to the End. A ring with the wrong facing stays inactive with all eyes in place. (minecraft.wiki, End portal frame; checked 31.12.2026)
- Nether portal: a survival player stands in it for 80 ticks (4 s) before travelling; arriving in the Nether, an existing portal within 16 blocks of the converted spot is used. (minecraft.wiki, Nether portal; checked December 2026)
- One piece of gold armor keeps piglins peaceful.
- Dropped items lie for 5 minutes (6000 ticks) and only despawn while their chunk is loaded. That is the clock for any trip back to a death spot; a different dimension (Nether, 8 blocks there per block here) does not fit into it on foot (U5.1).
- Beds explode in the Nether and the End. That is weapon and danger at once.
- In the End, crystals first; two of them stand in cages.
- Wither: 4 soul sand and 3 skulls. Below half health arrows bounce off.

### Ender dragon (1.21.1, minecraft.wiki, 21.12.2026)

- End crystals heal the dragon: 1 HP every 10 ticks (0.5 s) per nearby crystal, shown as a white beam. Destroying a crystal that is healing it takes 10 HP off the dragon. So no attack while a crystal still heals (E10.2).
- It takes damage only from players and explosions, about 75 % less except on the head. While perched it ignores arrows; firework rockets from a crossbow still hit.
- Main states: guarding (circles the pillars), strafing (after a crystal falls, fireball at the player), perching: it lands on the exit portal, 1.25 s later a 3 s breath around the portal (like a lingering potion of Harming, range 20 blocks), at most four breaths, then takeoff. After 50 HP damage while perched it takes off and the counter resets.
- The breath cloud stays on the ground like a lingering potion: walk out of it and stay outside (E10.3).
- Lab: `/summon ender_dragon 0 -40 0 {DragonPhase:3}` lands the dragon in the flat overworld at the map center (no fountain needed); it cycles phases 6, 7, 5 (scanning, attacking, breath) and is hittable. `DragonPhase` ids: 0 flying, 2 approach, 3 landing, 5-7 sitting, 10 hover.

## Crafting

- 1 log gives 4 planks (shapeless, 2x2 inventory grid). 2 planks in a column give 4 sticks. 4 planks (2x2) give
  1 crafting table. 3 planks above 2 sticks give 1 wooden pickaxe (3x3, crafting table needed). 3 oak logs
  therefore carry a wooden pickaxe with 3 planks and 2 sticks left over.
  (1.21.1 game data, `data/minecraft/recipe/{oak_planks,stick,crafting_table,wooden_pickaxe}.json`)

## Enchanting, brewing, trading

- 15 bookshelves with one block of air between them and the table give level 30.
- Repair is not at the enchanting table, but from librarians, fishing and chests.
- At the anvil, combine books first, then apply them to the tool: every round doubles the extra cost.
- 1 blaze powder is enough for 20 brewing operations. Almost every potion starts with nether wart.
- 1 blaze rod gives 2 blaze powder; 1 ender pearl and 1 blaze powder give 1 eye of ender. Both recipes are shapeless and fit the 2x2 inventory grid (1.21.1 game data, `data/minecraft/recipe/`).
- Redstone extends, glowstone strengthens, gunpowder makes a splash potion.
- Replacing a workstation rerolls the offers as long as no trade has been made yet.
- Curing a zombie villager with weakness and a golden apple gives a permanent discount.

## Building

Measurable, so usable later as a test:

| Feature | Target |
|---|---|
| Exterior materials | 3 to 6 |
| Distribution | about 60 % wall, 30 % frame and roof, 10 % accent |
| Longest smooth wall | 5 blocks |
| Wall depth | 3 layers: pillars forward, windows back |
| Roof | at least 1 block overhang, 0.5 to 1.5 times as high as the wall |
| Width | odd, so door and ridge sit centered |
| Window share | 10 to 30 %, not at corners |
| Interior | no cell with light 0, ceiling 3 to 4 high |
| Forbidden in wall and floor | dirt, grass, sand |

Order: outline, floor, walls with openings, windows, door, clean up, roof, light, check.

## Redstone

- 1 tick is 0.05 s. A signal reaches 15 blocks; a repeater makes it full again.
- Delay in ticks: repeater 2 to 8, comparator, torch and observer 2 each, dispenser 4.
- A torch burns out if it switches more than 8 times in 60 ticks.
- Pistons push at most 12 blocks. They do not move obsidian, chests or furnaces.
- Pistons and dispensers also react to power at the block **above** them, but only on the next block change next to them.
- The same circuit can behave differently when rotated.

**How to test a circuit in the lab:** freeze time with `tick freeze`, set inputs with `setblock … redstone_block`,
step with `tick step <n>`, read outputs with `execute if block …[lit=true]`. Try all combinations, then repeat in all
four directions.

**Learning order:** switch and lamp, piston door, clock and pulse, logic and memory, hopper and sorter, farms, computing.

## Farms

- Farmland needs water at most 4 blocks away and is trampled when jumping on it.
- Saplings need light 9 and space above.
- Always leave a pair of each animal species.
- Monsters spawn 24 to 128 blocks from the player, at most 70 at once.
- A hopper moves 1 item every 8 ticks (?).
