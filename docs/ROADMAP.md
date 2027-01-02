# Roadmap

As of 18.12.2026. The only task list. What the bot can and cannot do is in the [skilltree](skilltree/vanilla.md).

## Goal

**Blockmate: a companion you invite to your server.** It takes over what you do not feel like doing.
Being able to play through on its own is an ability, not the purpose.

| Topic | Decided |
|---|---|
| Play style | like a real player, no cheats. Reading wikis and guides is allowed |
| Order | vanilla first, then mods (e.g. "build a nuclear reactor" with mod wiki research) |
| Body | AltoClef fork in [`body/`](../body/README.md), Minecraft 1.21.1 |
| Planning | The LLM plans each stage anew. Within a stage everything runs without an LLM |
| Progress | An ability counts through a test **and** a real run in a fresh world |
| 100 % vanilla | Dragon run in one continuous run without X-ray, plus 16 masterpieces |
| World | `mc.kai.gg` runs on 1.21.1, world from 16.12.2026. The old one is deleted, the new one is not backed up on purpose (decided 20.12.2026) |

Reasons are in the [design](superpowers/specs/2026-12-15-skilltree-design.md).

## Steps

- [x] **1. Skilltree and research** ([plan](superpowers/plans/2026-12-15-skilltree-and-research.md))
- [x] **2. Body and test lab** ([plan](superpowers/plans/2026-12-16-body-and-lab.md)). Eating under fire:
  16 of 16, without the fix 0 of 6
- [x] **Cleanup.** Old system removed, [lessons](LESSONS.md) carried over, real run with one command
- [ ] **Switch Hermes over** with the [assignment](HERMES.md)
- [x] **4. Brain:** HTTP interface to the body, an order book for web and chat, new lean web UI
  ([plan](superpowers/plans/2026-12-16-brain-and-joining.md)). Joining: [README](../README.md#join-in)
- [ ] **Agent layer** ([plan](superpowers/plans/2026-12-18-agent-layer.md)). Decided 20.12.2026: **mixed operation**. Rules
  first, then the planner, and the agent only for what they cannot do: the next step depends on what is found, the sentence
  was not understood, or an order failed. Done: switch (`BLOCKMATE_AGENT=hybrid`, default), all abilities of the planner as
  a tool, one new attempt after a failure, lab test `A2`. Open: proof in real play, then see in `metrics.jsonl` what he is used for
- [x] **5. `mc.kai.gg` on 1.21.1**, new world. The bot was on it on 16.12. and collected wood
- [x] **Continuous operation:** UI with sign-in, "Join" and "Leave" ([guide](OPERATIONS.md)). Running since 16.12. on the
  Linux machine, the old console is switched off
- [x] **UI, step 1:** like a chat, agents on the left, one per server. Orders as a list that it checks off, plus an
  overview with map and inventory, memory and settings. Only one plays at a time
- [ ] **UI, step 2:** multiple agents at the same time. One Minecraft per agent with its own port, as many as
  memory allows (about 3 GB per agent). The list and `manager.py` are already built for this
- [ ] **Ready for an inhabited server:** [protecting builds](#b19-protect-builds) and [remembering](#b18-remember) are
  done in tests; still worth reviewing in real play
- [ ] **3. Dragon fight and survival:** M1 bow, E9 crystals, U8 food, U3 defense while eating are done; then U2 to U13.
  Running alongside over time
- [ ] **6. Runs to the dragon**, alongside first Blockmate tasks
- [ ] **7. Second bot**

## Next up

Also see the generated **Next up** line in the [README](../README.md#progress) from `docs/skilltree/skills.json`.

### U4 Avoid lava, even in combat (open)

**Problem:** Death 2 in run 1, all eyes of ender lost. `U4.1` (T1) escape route never runs along lava;
`U4.2` (T2) fight on an island in a lava lake without falling; `U4.3` (T2) mine a block next to lava:
seal the hole immediately, no damage.

**Run 28 (2026-12-24):** falling into lava again, this time in open ground — digging at y ≈ −19 he broke a stone wall
in front of a lava source, the lava ran into his tunnel and he burned from 20 to 0 in ~20 s with a water bucket in
his inventory. `U4.3` (T2, lab scene "Loch neben Lava", 8 of 8) is green: `SealLavaTask` breaks with `DestroyBlockTask`
and puts a throwaway block back into the hole at once (`Placement.placeAt` no longer walks there, also used by the
retreat wall); `Lava.mayDig` stops `DigTask` and `MineAndCollectTask` from breaking a block next to lava when there is
nothing to seal it with. Without the fix the scene dies in 10 s (`burned: 8`). Still open: U4.2 (fighting on an island
in a lava lake), the water bucket rescue when already in lava, and a real run that proves U4.3 without the lab.

**U4.5 (2026-12-30, green):** run-34 lost all its diamond gear by falling from y 64 into the lava sea, twice, each time one
second after a new path. `LavaLedgeMixin` holds him at an edge above lava as if he were sneaking (`Lava.keepOff`, T1);
lab 1 of 3 before, 8 of 8 after. Still open: a hit can knock him off, `EscapeFromLavaTask` hardly gets him out of a lava
sea. Going back to the Nether without gear after a death (run-34) is fixed, see U5.

**U4.2 (2026-12-24, green as coverage):** lab scene "Insel im Lavasee" (`body/lab/lava.py`, 5x5 stone island in a lava
lake, zombie on it, order `kill zombie 1`): 8 of 8, 2-3 s, no damage. `Lava.mayFlee` (T1 in `LavaTest`) stops
`RetreatTask` from fleeing when there is no land within `Lava.LOOK` steps; U2.2 retreat scenes still 2 of 2. Two
findings from the red versions go into the backlog: (1) without a fight order the bot stood still and was pushed one
block per zombie hit into the lava (idle, chain `User Tasks`, `MobDefenseChain` often did not engage), and (2) on a
3x3 island two hits are enough to push him over the edge (1 of 8) - keeping him off the lava edge in a fight is
still open.

**U4.4 water bucket (2026-12-24, green):** `Lava.quench` (T1 in `LavaTest`) and the `WorldSurvivalChain` hook put
water at his feet when he is in lava with a bucket in the overworld; without a bucket `EscapeFromLavaTask` as before.
Lab scene "Wasser in Lava" 8 of 8: the water must go through `interactItem` (the block click alone answers PASS, the
bucket works in `Item.use`), and the look has to be sent as `PlayerMoveC2SPacket.LookAndOnGround` in the same tick
(Baritone otherwise turns the view back, so `forceCancel` first). Learned on the way: the survival chains are only
polled once a user task runs - after `/stopp` the `TaskRunner` sits still, the same reason the bot did not defend
himself idle in U4.2; still open: 2 of 16 runs lose the race against the lava damage (the click came only after five
damage ticks, every fifth or twelfth run) - the scene uses Resistance V so the check measures the water, not the race.

### U5 After a death (done in tests)

**U5.4, U5.5 (2026-12-30, green):** run-34 died in lava twice and went back to the Nether with dirt and a stone pickaxe.
`PlayThroughTask` only noticed a death if it was ticked while he was dead; in lava another chain steers. The old run went
on, its gather list empty since the first trip. Now the dead old player entity tells (8 of 8, before 0 of 2). Also, every
short interruption threw away the way back to his items (8 of 8, before 0 of 2).
**Still open:** in 1 of 8 rounds with real trees he put the crafting table up in a tree, could not reach it and lost
100 s; the scene now uses logs on the ground. He starts over with stone tools, how fully geared he then enters the Nether
only a real run shows.

### U6 Secure valuables in a chest first (done in tests)

**Problem:** run 1 lost 14 eyes of ender in lava, run-28 the diamond pickaxe and 140 deepslate.
**Done:** `U6.1` (T1 `ValuablesTest`) `decide/Valuables`: eyes of ender, pearls, blaze rods and powder, diamonds,
emeralds, diamond tools (only if he has the same one of iron, `U6.4`), obsidian stay in the chest; food, torches, bucket, iron tools come along.
`U6.2` (T2, scene "Wertsachen in die Truhe", 8 of 8) body command `secure` (`SecureValuablesTask` over
`StoreNearbyTask`): puts those items into his own chest (places one with the chest item), keeps food, torches,
water bucket and iron pickaxe, and takes the eyes out of the same chest again. Started through the body API and
the `Commands.KNOWN` list, and from chat: "secure the valuables" / "sicher die wertsachen" (art `sichern` in
understand/planner/worker/tools, survey case `chest-secure` works through the web path in 6 s).
`U6.3` (T2, scene "Wertsachen vor dem Nether", 8 of 8): `ValuableChain` (priority 52) sees the user task tree going
to the Nether (`EnterNetherPortalTask`, or the portal build `ConstructNetherPortalBucketTask`/`ObsidianTask` - with
no portal nearby the tree carries the build, not the enter task) and runs `SecureValuablesTask` once if valuables
are in the bag and he can store them (chest or planks); `Valuables.beforeRiskyTrip` gates it. Two pitfalls: a chain
whose `isActive()` is false is never asked for its priority, and after `/stopp` no user task means no hook. Still
open: the same before the End and before a deep mining trip, and a real-run proof.

### U7 Recognize being stuck (done in tests)

**Problem:** Runs 2, 9 and 10 stood still until the run ended (run 10: standstill after 63 min).

**Done:** `U7.1` (T1) is green: `decide/Stuck.java` decides when the run counts as stuck (60 s without progress)
and whether to try another path first, then another goal. `U7.2` (T2) is green: `StuckChain` watches position
and inventory; after 60 s without progress it interrupts the stuck task and `BreakOutTask` breaks feet- and
head-high blocks toward open air and walks out, the second time trying another direction (lab scene
"Eingemauert", 8 of 8, 2026-12-20). Real-game proof still open.

**Run 11 (2026-12-20):** break-out sideways on a nether fortress bridge sent him 23 blocks down; a standstill of
12 minutes at an unreachable crafting table was not noticed because moving items between slots counted as
progress. `U7.3` (T2): break out only where there is ground below. The progress check now counts items per kind.
Death 2 of run 11 is still open (U4): collecting lava for the portal he dug toward the source from below and stood
at y19 under the lava at y20 (78, 19, -16). A lab scene with lava in open ground does not reproduce it; it needs a
source enclosed in stone above a tunnel.
Death 1 of run 11 also had a second cause: at 1.6 health with four kinds of food he did not eat for three minutes.
With an enemy within 6 blocks the choice was always fight or flee, even when the enemy could not reach him.
`U8.4` (T1 `Threat`): no hit for 3 seconds means eat first. Open: no lab scene yet. A zombie behind glass, 3 or 6 blocks away, never started the defence, so the scene was green even with the old rule.

**Run 35 (2026-12-30), `U9.4`:** two holds in a trial chamber, both invisible to `StuckChain`, because it stays silent
while another chain leads. First 8.5 minutes, exactly from dusk to dawn: 12 failed clicks on the same two neighbouring
blocks, most likely a bed of the chamber. The bot now gives up on a bed after 45 s without sleeping, until morning.
Then 10 minutes on the spot in daylight, after a fight with skeletons. A thunderstorm was suspected first: `Night` said
sleep, but the sleep task counted as finished by day, so the two took turns every tick. That fault was real and is fixed
(lab 0 of 2 before), but it was most likely not what stopped run 35, see run 36.

**Run 36 (2026-12-30), `U2.5`:** the same hold again, this time with clear weather in the saved world: shot at by skeletons,
walled in, healed, then 10 minutes in his own wall. `ProjectileProtectionWallTask.isEqual` returned `true` for every task.
Once it was finished, the defence could no longer swap it for the retreat, but kept the priority of the retreat (72)
forever, even with all archers gone. One line fixes it. The scene stood still in 2 of 5 rounds before, 8 of 8 get out now.
The run logs do not name the task, so the link is inferred; from now on `[still]` prints it whenever he stands for 30 s.
Found on the way: the lab scenes of `U2.3` were red (0 of 6). They played at night, and since `U9.2` (2026-12-25) the bot
walls himself in at night. They now play by day, 24 of 24; the bot itself was fine.

**`U7.12` (2026-12-30):** seen while replaying run 35 in a real trial chamber, but not its cause. Iron counts by
1/distance², food by 1/distance; if the way to the iron first leads away from it, a chicken wins on the way, then the iron
again. Lab before: 0 of 3, about 45 turns in 75 s. If the bot switches A, B, A at the same place within 30 s, it now stays
with the current goal for up to 60 s (`decide/Swing.java`). This replaces the old brake (10 s, fired 9 times in run 35).

**Run 37 (2026-12-30), `U7.13`:** first run to E6 without a death (52 minutes), then 10 minutes on the spot in the nether.
With enough blaze rods the bot walked away from the old fortress while he knew its bricks, but searched for "fortress or
warped forest" as soon as he knew none, found the same fortress and turned back (343 times). Both happened at one chunk
border: the block scanner keeps only the 40 nearest bricks, and those can be in unloaded chunks while others are still
loaded. If only pearls are missing, the fortress no longer counts. Lab before: 0 of 3, now 8 of 8. `StuckChain` noticed
the hold, but changing the target led back to the same chunk every time. `U2.5` was not needed in this run, so it is
still unproven outside the lab.

**Run 38 (2026-12-30):** E1 to E8, in the End after 83 minutes, 6 of 10 crystals destroyed in under 4 minutes without a
bow, then dead; ended by the time limit (150 minutes). The search in the nether did not hang again (`U7.13`: 5 searches
instead of 343). Open from this run:
- **Dragon breath on his own tower:** while building up to a crystal (height 73) he stood in the breath for 4 seconds
  without moving, 19.7 to 0. Fixed (`E10.6`): it was not his first cloud of the fight. The escape task still held the goal
  of the first one, long reached, counted as finished and never ran. Lab before: 1 of 3 with a second cloud (3 of 3 with
  only one), now 8 of 8. Replaying the saved End showed two more ways to die at the foot of the tower (`E10.7`, T1): he dug
  through the obsidian tower (9 s per block) and followed an old path that started elsewhere. There 3 deaths in 8
  rounds before, 0 in 8 now. Not yet confirmed in a full run.
- **Stays on the tower after the last crystal** (`E9.4`): fixed. `KillEnderDragonTask` dropped the crystal task as soon as
  no crystal was alive (since `E10.2`), so he never climbed down. Lab before: 0 of 3, now 8 of 8 in all three scenes. Full
  runs were not affected: there `BeatMinecraftTask` runs the crystal task itself and waits until it is finished.
- **Drowned with a trident:** killed in the water at 11.6 health by three hits within 30 seconds.
- **Night in the nether:** he walled himself in for more than 5 minutes "until morning" (`NightChain` does not check
  the dimension).
- After the death he needed about 50 minutes for new diamond gear and did not get back to the End.

**Run-39 (89 min, standstill at y 50, E4 only):**
- **He locks his only pickaxe away before the Nether** (`U6.3`): at 16 min diamond pickaxe, diamond sword and 3 diamonds
  left the bag at once, no death. `Valuables` puts diamond tools into the chest, and `BeatMinecraftTask` has thrown iron and
  stone pickaxes away as soon as he owned the diamond one, so nothing is left to dig with. Replayed twice with the same bag:
  gone within seconds of "Going to Nether", found in his own chest. After that he wore out one stone pickaxe after the
  other; the last one was gone at 62 min. Fixed (`U6.4`): a diamond tool only goes into the chest if the same one of iron
  is in the bag. The price: if he dies in the Nether, the diamond pickaxe can be lost. Not yet confirmed in a full run.
- **Then he stands still without a pickaxe:** the last 24 min within a few blocks in his own shaft, 265 cobblestone in the
  bag. Reproduced with the same bag 25 blocks deep in real terrain (seed 8150099166651653974, bot at -5 38 1, `@gamer`):
  one of two worlds stood still for the whole 330 s. Cause there: digging stone by hand is so expensive that the path
  search to the surface ends after its 2 s (`failureTimeoutMS`) without any path, 110 searches, 0 paths. After 6 s
  `DestroyBlockTask` drops the tree as unreachable and takes the next one. `StuckChain` fired 5 times, but `BreakOutTask`
  got him nowhere. Same world and spot with a stone pickaxe: 8 paths, at the surface after about 100 s. The table within
  40 blocks was not the cause: walled in with stone in the flat lab he digs up to it by hand in 3 min. That run-39 hung
  for the same reason is likely, not proven (log gone). Fixed (`U7.14`, old code 0 of 2, new 16 of 16): after a minute
  without getting higher he digs up by hand, block by block, and at the surface forgets which trees were unreachable from
  below. Same world and spot: at the surface after about 220 s. Not yet confirmed in a full run.

**Run-40 (13 min, standstill in a mangrove swamp, E2 only):** from 3 min on he stood on a root with a stone pickaxe and
needed stone, 9 rescue attempts did not move him. Reproduced in the same world (seed -554419376697325379, bot at
-28.9 63 59.7, `@gamer`). Three causes, all fixed (`U7.15`):
- Baritone did not count mud as floor and took leaves standing in water for water (`SwampPathMixin`).
- The nearest stone was under water. At the surface he now takes stone on land first, up to 64 blocks away.
- "Other goal" of `StuckChain` only broke through walls, in the open it did nothing. Now he walks 40 blocks away.

Same world and spot afterwards: all stone tools after 30 s, first iron after 180 s. Not yet confirmed in a full run. U6.4 and
U7.14 were not reached in this run and are still unconfirmed there too.

**Run-41 (83 min, standstill in the Nether with all 14 eyes, E7, no death):**
- **He wanted to build a chest in the Nether:** on the way home `ValuableChain` (`U6.3`) took the portal for a risky trip.
  Because of 2 diamonds he looked for trees for 12 min, with priority over everything else. `StuckChain` never fired, it
  stays quiet while another chain leads. In the lab with warped trees nearby it was worse: he locked all 14 eyes into a
  chest in the Nether and went home without them. Fixed (`U6.5`, old code 0 of 2, new 8 of 8): only in the Overworld.
- **`U6.4` confirmed in a full run:** diamond pickaxe and sword came along into the Nether. The pickaxe was gone at 70 min
  while digging basalt, probably worn out.
- `U7.14` and `U7.15` did not come up (no message in the log) and are still unconfirmed.
- Open: no spare pickaxe and no material for one in the Nether. Open: a standstill in a chain other than the user task
  is never resolved.

**Run-42 (114 min, E6, 3 deaths):** 14 blaze powder and 8 of 14 pearls after 35 min, then dead in lava, nothing recovered.
- **He neither ate nor hit for 10 min:** the iron pickaxe was nearly broken, so the playthrough put the stone pickaxe into
  his hand to spare it. Food and sword go into the same hotbar slot and pushed it back into the bag, so it came back every
  tick. Right-click raised the shield, food fell to 6 with seven meals in the bag, and the sheep next to him lived. Fixed
  (`U8.6`, old code 0 of 3 in both scenes, new 8 of 8 each): the stone pickaxe now takes the slot of the worn one.
- **Death 1, he ate in the lava (Nether, 381 39 49):** chasing an enderman he stepped into a small pool, firm ground two
  blocks away, and crawled on the spot for 10 s until he was dead. All diamond gear lost. The escape held right click to
  eat, which slows him to a fifth. Fixed (`U4.6`, old code 0 of 4 with 5 to 6 s, new 8 of 8 with 1.4 to 2.9 s): get out
  first, eat later. Open: he still steps into lava while chasing.
- **Open, death 2 (zombie):** seven hits in 8 s with the shield up and an empty hand, he never hit back.
- **Open, death 3 (spider, skeleton):** on the way back to the death spot, 20 to 0 health with the stone sword.
- `U6.5`, `U7.14` and `U7.15` were not reached and are still unconfirmed in a full run.

**Run-43 (77 min, E6, no death, standstill in the Nether):** all blaze powder after 36 min, then 40 min without finding a
warped forest, no pearls.
- **Exploring found no path, 492 times at the same spot:** on a steep slope above the lava sea (-1162 63 -43, seed
  5117317678397837755) the search for unexplored land gave up every 2 s for 18 min. A plain goal found a path from there
  in all six directions tried. Fixed (`U7.16`, T1): after three failures he walks 40 blocks in a plain direction first,
  another one each time. Replayed with the saved world: before 0 blocks in 100 s, now away within 16 s, four of four.
- `U8.6`, `U4.6`, `U6.5`, `U7.14` and `U7.15` did not come up, still unconfirmed in a full run.
- Open: the search for a warped forest has no plan B when there is none nearby.

**Run-44 (74 min, E5, no death, standstill in the Nether):** all 14 pearls after 58 min, no blaze rods.
- **He shuttled over 4 blocks for 11 min:** pearls done, only the fortress missing. Whenever no warped block was in sight he
  searched "fortress or warped forest", found the forest again and turned back. Mirror image of `U7.13`. Fixed (`U7.17`,
  old code 0 of 2, new 8 of 8): with the pearls done only the fortress counts. Lab scene only: replaying the saved world
  did not show it, a restart changes what he remembers.
- **`U7.16` came up once and helped:** exploring found no path, he walked away and went on searching.
- `U8.6`, `U4.6`, `U6.5`, `U7.14` and `U7.15` did not come up, still unconfirmed in a full run.
- Open: `StuckChain` did not notice the shuttling in 11 min.

**Run-45 (113 min, E7, no death, standstill over the stronghold):** all eyes after 50 min, stronghold found after 68 min.
- **The stronghold lay under 28 blocks of sea:** the path search only swims at the surface, so for 42 min no goal below the
  sea floor had a path. Fixed (`E8.6`, old code 0 of 1, new 32 of 32 over four scenes): he sinks, digs three blocks in, closes the hole above
  his head and goes on dry. In the saved world of this run he stood inside the stronghold after under 2 min (1 of 1).
- **The first version of the dive was nearly fatal:** a 12 min replay of the saved world reached the End, but needed four
  dives and came down to 2.9 health. Sometimes digging made no progress on the gravel for 10 s, he ate under water, and he
  turned back only at 11 health with 28 blocks still to swim. Now he lets go after 2 s without progress, surfaces after 4 s,
  does not eat while diving and does not start hungry. If the ground never gives way he comes up with 11 to 16 health (old
  code: 5). Replay: twelve dives, none lost health. Ten got through, two were still digging when the measurement ended.
- **Detour for obsidian:** most of that time he wanted to cast one obsidian block. It is only needed for the bed trick
  against the dragon, and he had no beds. Fixed (`E8.7`): without beds he goes straight to the portal frames.
- Open: why digging sometimes makes no progress. It did not come up again in the twelve dives. The log line
  `[dive] Graben haengt` now says what he held and looked at.
- Open: in that replay he stood on the arrival platform in the End for about 3 min before he started bridging.
- Open: in an air pocket inside an iceberg (1324 52 -515) he still finds no way out. He drifted there from the stronghold.

**Run-46 (102 min, E5, two deaths, counted as a standstill):** pearls 6 of 14, no stronghold, so the dive was not tested.
- **A swarm of zombified piglins killed him with full diamond gear and 95 cobblestone left.** While he walled himself in, the
  rules for sword and shield kept taking the blocks out of his hand, and where a piglin stood the wall kept a hole. Fixed
  (`U2.6`, 16 piglins: old code 0 of 3, new 8 of 8): in a melee swarm he builds three blocks up, where they cannot reach
  him, eats and fights from there. With 8 or more he goes up at once; waiting until he was hurt left him at 2 to 11 health.
- **At 3.3 health he fled on the spot for 9 min** until a skeleton shot him. Enemies counted up to 26 blocks away, the flight
  ended at 24, and without blocks he could not wall himself in. Fixed (`U2.7`, old code 0 of 1, new 8 of 8): enemies count
  up to 20 blocks, and once they are further away he goes on.
- **A thunderstorm at dawn kept him in his night wall** until the 10 min standstill limit ended the run. Fixed (`U9.5`, old
  code 0 of 2, new 16 of 16): without a bed he walls himself in only at night, not for a storm by day.
- **About 18 min at a jungle temple chest with a dirt block on top,** probably his own. Such a chest does not open, and he kept
  clicking. Fixed (`U7.18`, old code 0 of 1, new 16 of 16): he clears the block off first.
- Open: the nights without a bed, about 20 min walled in.
- Open: in the scene of `U2.5` the wall is not always complete (4 of 7 runs), he still got out every time.
- Open: what made the piglins angry. He had killed two, there was no damage before the attack.

### B14 Light up the area (done in tests)

`B14.1` (T1) is green: as few torches as possible for an area. `B14.2` (T2) is green: find dark spots and light
them (8 of 8, 2026-12-19). Real-game proof still open.

### U2 Get to safety at low health (done in tests)

**Problem:** Run 1 stood around for 90 seconds with 8.5 health and then died. Run 3 died after 90 seconds with 8.5
health. `U2.3` is green: continue while hurt as long as no enemy is in sight.

**Done:** `U2.1` (T1) is green: `decide/Retreat.java` decides when to retreat by health, enemies and food.
`U2.2` (T2) is green: `RetreatTask` runs away, walls itself in with cobblestone, eats and heals, then breaks out and
continues (lab scene "Rueckzug und heilen", 8 of 8). After run 10 (Zombified Piglin swarm):
`Retreat.wallNow` walls in immediately when an enemy is within 4 blocks, health is 6 or less, or
8 s of fleeing brought no distance; covered by `RetreatTest` and re-run 8 of 8 on 2026-12-20.
Real-game proof still open.

## Longer-term proposals

### B19 Protect builds

Done in tests. `B19.1` and `B19.2` are green: paths go around the house, foreign builds and protected areas are left alone.

### B18 Remember

Done in tests. `B18.1` and `B18.2` are green: memory survives a restart, "go home" works.

### B22 External schematics and blueprint library

Plan: [2026-12-18-schematics-and-blueprints.md](superpowers/plans/2026-12-18-schematics-and-blueprints.md)

Imported `.schem`/`.litematic` plans for multi-storey houses, farms, redstone and decorations become internal plans,
are validated for 1.21.1 and shown before building. Licences do not matter for this personal project. `B11`/`B12`
stay the fallback; `B22` covers the imported path.

Working now: NBT/Litematica/Sponge importer, palette/cells plans in the body plus shared plan folder, search and
download adapters for Abfielder and MineSchematic, scoring with optional small model calls, chat follow-ups,
preview/yes flow, and tests. Late placement now covers water buckets, farmland tilled with a wooden hoe, common
crops and common redstone blocks, so simple farm blueprints import and build. MineSchematic downloads currently
return a CAPTCHA wall, so Abfielder is the download fallback. The body also serves `GET /plaene` with built-in, curated and imported plans; `plans/index.json` indexes the
built-in catalogue, the UI lists plans with source/tags/size/materials/simplifications and can search/download
plans directly. Curated plans come from Abfielder (`web_tiny_starter_home`, `web_medieval_house`,
`web_sugar_cane_farm`). Newer/modded block IDs are mapped or dropped with a recorded conversion note, and plans
are checked against the real 1.21.1 registry before preview or build.
`B22.2` is green in the real lab: an imported two-storey house (200 of 200 blocks) and farm (34 of 34 blocks)
built 8 of 8 times, 16 of 16 total. `B22.3` is green too: the curated Abfielder tiny starter home built through
the real chat, preview and yes flow 8 of 8 times (144 of 144 blocks each).

## Open

- **Swimming under a ceiling (U11.1):** in a water tank with a glass ceiling just above the surface the bot holds
  jump against the ceiling under a `goto` task (head never gets out of the water) and drowns; it does not look for an
  opening to the side. The lab check U11.1 (`body/lab/water.py`, two scenes with an open top) is green with the old
  body and counts as coverage; the closed-ceiling variant was 0 of 1 (drowned after 24 s) and is not fixed.
- **Daily lab run:** it was cancelled at its 2.5 hour limit on 19. and 20.12.2026 because it always played everything. Since
  20.12.2026 it only plays the tests concerned by the last day (`lab.py changed`). The full suite (about 3 hours estimated)
  only runs on demand and has not been complete since then.
- **What an ordinary player asks for** was played through once in the real game, 128 wishes. What works, what does not and
  where to start is in [CAPABILITIES.md](CAPABILITIES.md). Good place to pick the next small task.
- **Delivery to someone out of sight** (B20.3): the items go into a chest, a known one within 48 blocks or a new one, and the
  bot says where. Only if that fails he waits on the spot. Open: he does not bring them later by himself when the player
  comes back; "get me 5 wood from the chest" does it.
- **Waiting and coming** (B2) works: "wait here" holds the spot within 2 blocks, "come here" from far away asks for
  coordinates. Open: it only sees players up to about 100 blocks away. Farther away it cannot find anyone who gives
  no coordinates.
- **Foreign chests** (B20) works: it only opens a chest it placed or an owner said "yes" to. Open: releases are per place,
  not per server. Releasing and revoking works in the memory tab; revoking in chat does not yet.
- **Map from above:** The UI shows the trail, players and remembered places as waypoints (click to walk there, create
  on the map). For terrain the body would need a new query, e.g. `GET /karte` with the top block per cell, i.e. a
  change in `body/` with a lab test.
- **Specialization is only a label.** What an agent can do does not depend on it yet.
- **Command palette** (⌘K: switch agent, stop) like in the old UI would be nice, not necessary.
- **The UI only shows its own bot.** If it runs through `scripts/play.py` on another machine, the service
  reports "Not on the server."
- **Servers with authentication are postponed** (decided 20.12.2026): everything runs with `online-mode=false` for now. The bot's
  Minecraft account has expired; `python3 scripts/ms_login.py` is only needed once such servers matter again.
- **Night run is skipped if the bot plays at 01:30.** It could pause briefly by itself.
- **House from chat** (B12) works: "build a house for 2 people" first shows the plan, builds after "yes". Still
  missing: **beds**: the body does not place them, it would need to do that by hand like doors. Without a number of
  people it asks. External blueprint search ("build a medieval house") imports `.litematic`/`.schem` plans from
  Abfielder/MineSchematic, including simple farms with water, crops and common redstone; beds, signs, rails, levers
  and forbidden blocks still reject a plan
  ([external blueprint plan](superpowers/plans/2026-12-18-schematics-and-blueprints.md)).
- **After a failure** the agent gets one attempt with the new state (mixed operation, 20.12.2026). He notices it late: a stage
  only counts as failed after 3 rounds without progress. He does not step in when the bot only
  needs coordinates or lost sight of a player.
- **Blueprint search below the chat** still looks unfinished: three controls in a row, the button on a line of its own.
- **Without an order** he defends himself, eats and does small work nearby (B25, 20.12.2026): field and tree farm next to a
  chest, replant his stumps, put ballast into our chest, sleep when a bed is left over, go back to his place. He starts after
  45 seconds of quiet, "stop" gives 15 minutes of rest, "mach nichts von selbst" turns the work off. Every one of
  these can be switched off in the settings under "Behaviour", as can two tree rules (decided 20.12.2026): a started tree
  is felled completely (B4.4), one tree after the other (B4.5, 21.12.2026), and breaking leaves for saplings (off: he waits until the leaves fall by themselves). He puts the harvest
  into a foreign chest only if it stands open next to the field, and never takes anything out. Still missing: animals,
  hunting for food when his own runs out, melons, pumpkins and sugar cane.
- **Wild orders that still fail at the body:** taming animals (B7), attacking a specific animal on command. Also
  equipping armor and sleeping: AltoClef can do both, the interface does not pass them through yet and does not report
  what it wears. The full list with starting points: [CAPABILITIES.md](CAPABILITIES.md#good-next-tasks).
- **From the End back to the overworld** does not work, the body has no way for it. It reports after 9 minutes.
- **"Bring" is only half proven:** The brain sees that items are gone, not that they arrived. In the lab the server
  checks (B15.3, 8 of 8).
- **Search without end:** In a desert the bot ran around for 8 minutes and found only 3 logs. After 15 minutes without
  growth it gives up. It could say so before.
- **Stuck after death in the End** (runs 2 and 6): With 10 health or less the bot constantly dodged arrows or fled,
  even when nothing was there. Fixed (U2.3). For run 2 that is the likely cause; for run 6 it is proven.
- **Stuck in the Nether while looking for a warped forest** (run 14, no death, E1–E6 by 27 min): after 40 min of
  chunk search near (-1016, 65, -367) Baritone said "Failed" every 2 s, the bot stood 10 min still (0 pearls, 14
  blaze powder in the bag) and the standstill limit ended the run at 77 min. The old "stuck" reaction (other way,
  other goal) fired but could not move him. Fixed (U7.4): the search origin follows the bot; run 15 found the
  warped forest and the fortress and had 14 eyes of ender by min 41 without a single failed search.
- **Waiting for endermen to spawn while one pearl is missing** (run 27 — the best run in days: E1 0′, E2 1′,
  E3 7′, E4 12′, E5 22′, E6 25′, E7 38′, no deaths, 10 white beds crafted from sheep with shears, 14 eyes,
  diamond armour, standstill after 86 min): after triangulating the stronghold with thrown eyes it had 11 eyes,
  needed one more pearl, went to the warped forest, fought an enderman (14.9 → 12.3 hp, on fire) but got no
  pearl, then stood at (−4.5, 56, −243.5) from 16:28 with "Waiting for endermen to spawn..." — `getEnderPearlTask`
  returns null when no enderman is reachable — while `[stuck]` fired every 60 s until the standstill. Inside the
  warped forest it should keep walking after a short wait. Open.
- **E7.1 pearl hunt: one slow round** (2026-12-29, lab 16 of 16): with no enderman near warped blocks he now walks around
  after 10 s instead of standing still for good, does not wall himself in at night while one is there, and fights under the
  roof. One Nether round took 236 of 240 s: about 40 s on an enderman that had teleported onto the ceiling of the test
  room, and about 42 s to pick up the pearl at the end. Why the pickup was slow is not known. Open.
- **An angry enderman that already stands next to him** (found and fixed 2026-12-29, U13.3, lab 24 of 24): the roof was
  built around its head and locked it in with him. Now he knocks it out first and keeps its side open until it is outside.
  Still open: if a roof fails for another reason he has none for 30 s (`RoofTask.pausedUntil`); several angry endermen at
  once are untested.
- **Stuck walking to a crafting table two blocks below** (run 26, E1–E2 by 2 min, no death, standstill after
  12 min): it wanted to cook 5 beef in a smoker and craft the smoker at the crafting table at (−108, 62, −14) but
  stood at (−106.9, 64.0, −13.2) for 9 minutes ("Doing stuff in [smoker] container: cooked_beef x 5 → Doing stuff
  in crafting_table container: [[smoker]] → Walking to container... −108, 62, −14 → CraftGenericWithRecipeBooksTask
  (w/ RECIPE): Recipe{minecraft:smoker} → Receiving output → Quick moving output"); `[stuck]` fired every 60 s and
  the break-out found nothing, and only one `movements considered` line in the whole log — Baritone was not even
  asked. Cause: `BeatMinecraftTask.addCookFoodTasks` (priority 125 = 5 raw beef × 25) always builds a
  `SmeltInSmokerTask`; with no smoker the task builds one: "Getting container item → Doing stuff in crafting_table
  container [[smoker]] → CraftGenericWithRecipeBooksTask" looped silently between "Walking to container" and
  "Receiving output / Quick moving output" (a QUICK_MOVE on an empty output slot every tick), interleaved with
  "Getting Fuel / Collect fuel x6 / Mine and collect [coal]". Fixed (U8.5, T1): no smoker in reach and none carried
  but a furnace at hand (inventory or known block) → `SmeltInFurnaceTask`; wired in `addCookFoodTasks` and
  `CollectMeatTask`. The silent recipe-book loop itself is still open; U8.5 was not yet exercised in a run.
- **Burned to death in a fortress, then a Breeze in a trial chamber** (run 25, E1–E5 by 16 min, 2 deaths,
  standstill after 57 min): in the Nether at 13.6 hp a blaze fireball set him on fire; every fireball re-ignites
  (5 s, 1 hp/s) and a wither skeleton joined: 16.9 → 0 in ~10 s while `hand=bread` (trying to eat and burning),
  shield up and down, `chain=Mob Defense`. `Retreat.now` starts at 10 hp — too late. Fixed (U2.4, T1): burning in
  the Nether (no fire resistance) counts as one more enemy, so the swarm threshold applies (retreat at 7 hearts).
  After the restart the run died again: "was slain by Breeze" at (114, −22, 81) while mining for diamonds near
  y = −20 (a trial chamber): new, open. E8.5 (bed plan) and U2.4 were not exercised in this run.
- **Stuck gathering wool for beds before the stronghold search** (run 24, E1–E7 by 51 min, no death, standstill
  after 80 min): eyes of ender were done at 51 min, then it wanted 10 beds ("Getting beds before stronghold
  search → Crafting bed x 10 → Shearing Sheep → Wander for Infinity blocks → Exploring"), had 1 black wool, no
  planks and no logs, and sat in "Mining or Collecting → Waiting for calculations I think (wandering)" for 10
  minutes; `[stuck]` fired every 60 s and the break-out found nothing, no `[Baritone] Failed` in the log. The
  E10.5 breath fix was not exercised (the run never reached the End). Cause: `CollectBedTask` flips between
  mining village beds and collecting wool (999999 sentinel); the wool branch picks a sheep that Baritone cannot
  reach and re-plans every second (185 000 movements considered, open set ~4 500, growing), while the state
  flips back and forth so the path is cancelled again and again. Fixed (E8.5, T1): after 3 minutes without a
  new bed or wool the bed plan is dropped and the run goes on to the stronghold without beds (`No beds, regular
  strats`, the way run 23 got to the dragon). The unreachable-sheep loop itself is still open.
- **Reached the End, died to the dragon's breath** (run 23, E1–E9 by 62 min, standstill after 84 min, 1 death):
  E6 39 min, E7 40 min, E8 55 min, E9 62 min — first end portal, first crystals, first dragon. At 02:36 in the
  End the dragon perched and breathed on him: he stood at (−13, 62, −6) for 10 s (timeline t=3913 and t=3924 the
  same spot) and took 4 damage per hit (`indirectMagic`), 20 → 16 → 12 → 8 → 4 → 1 → dead, moving only 5 blocks
  in 8 s. E10.3 (leave the breath) is T2 green as an idle, open-plateau scene; the added scene "Atemwolke im
  Kampf" (sitting dragon, `drache` task running) is green too — 0 damage in 6.3 s of breath — so it does not
  reproduce the death yet. Log evidence for the cause: no Baritone A* line at all in 02:36:2x–4x, and the chain was
  Mob Defense — the escape task ran but never set a goal: `CustomGoalProcess.isActive()` is `state != NONE`, and
  the rail task had left an unreachable goal (fountain spot three blocks below the surface) in state GOAL_SET, so
  `CustomBaritoneGoalTask` never called `setGoalAndPath`. Fix (E10.5, T1): RunAwayFromDragonsBreathTask drops a
  foreign Baritone goal and recomputes its own escape goal (at most once a second while the breath is on it).
  Still not lab-reproduced (the flat lab has no bedrock fountain and no unreachable rail goal).
- **Burned in a fortress, then stuck at a crafting table without food** (run 22, E1–E5 by 26 min, standstill after
  49 min, 1 death): at 22:31 in the Nether a blaze fireball set him on fire; he kept fighting (chain Mob Defense,
  shield up, diamond sword) while burning for 6 s and died (11.3 → 0, also hit by a zombified piglin). The
  survival chain's fire branch did not take over (no task of its own), so U11.5 was not exercised. After the
  restart (U5) he ended in front of a crafting table ("Getting buckets", bucket × 2) with no food, health 12,
  food 3; the stuck chain fired every 60 s ("anderes Ziel") but the break-out found nothing and he stood still for
  10 minutes. E5.4 was used once in this run ("Too far to place: walking there first", furnace at −73, 70, 187).
  E6.3: gold-helmet gear already exists in BeatMinecraftTask (gather 5 raw gold, smelt, craft at priority 400,
  equip GOLDEN_HELMET in the Nether); left as it is. Open: whether a helmet was worn in run 21 — that death had
  a piglin brute (ignores gold armour) and piglins.
- **Piglin brute and a skeleton, then the cast hang again** (run 21, E1–E6 by 50 min, standstill after 84 min):
  at 57 min a piglin brute took him from 17.6 to 2.6 hp in the Nether (the U2.1 swarm retreat did not save him);
  after the restart (U5) a skeleton shot him at y = −3 with 5 food while he gathered for the new portal. After
  the second restart he stood with an empty inventory at (184, 63, 68) with the task "Placing obsidian at
  (428, −55, 132) with a cast → Place structure{...} → Letting baritone place a block": the cast place is 250
  blocks away in a cave and Baritone's builder never walks there (run 20 had (316, −55, −138)). Fixed (E5.4):
  PlaceBlockTask walks to the spot with a normal GetToBlock first when it is more than 4 blocks away.
- **Crash in TimeoutWanderTask** (aborted run, E1–E7 by 47 min, no death): with U11.5 the survival chain handed the
  chain a fresh `TimeoutWanderTask`; `SingleTaskChain.onTick` asks `isFinished()` before the task's first tick ever
  sets `origin` → `NullPointerException` in `squaredDistanceTo`, the client went down. Fixed: `origin != null` in
  `isFinished`. The aborted run gets no number; it had 7 blaze rods and 14 eyes of ender at 47 minutes.
- **Lava in the Nether, then a hang at the portal cast** (run 20, E1–E5 by 21 min, standstill after 48 min): at
  27 min the bot fell into lava in the Nether (y ≈ 30) and burned from 13.3 to 0 in 6 s; EscapeFromLavaTask
  holds jump and sprint and even eats, but it did not get out. After the restart (U5) it stood at its old spot
  (4.3, 62–63, −7.7) for 10 minutes with the task "Construct Nether Portal → Placing obsidian at
  (316, −55, −138) with a cast" while Baritone kept searching paths and "Duct tape: Refreshing inventory" ran
  every ~11 s. It bounced in place (y 62.3 ↔ 63.1); the jump counted as a block of progress, so the stuck chain
  stayed silent (0 messages). Fixed (U7.8): progress is measured horizontally only. Still open: the lava escape
  itself and why it tried the cast 300 blocks away without walking there.
- **Two deaths in the Nether** (run 19, E1–E5 by 34 min, standstill after 101 min): (1) at 47 min a hoglin, a
  piglin brute and piglins hit him from 20 to 0 in 14 s; the retreat only started below 5 hearts (10.7) and had
  six seconds left. Retreat now starts at 7 hearts when three or more enemies are on him (U2.1). (2) After the
  restart he stepped through his portal into fire: 60 s burning, 20 → 0 hp, with the survival chain active (it
  punched the fire block it stood in instead of stepping out). In the Nether, where water evaporates, he now
  wanders out of the fire first (U11.5). U5 worked twice: after both deaths he restarted and re-geared.
- **Stuck retries restarted the game task every 5 s** (run 18, no death, E1–E3 by 9 min): after the stone pickaxe
  the bot wanted a spare (the iron pickaxe was nearly worn), needed a crafting table → 4 planks → logs, and no
  tree was in reach. The U7.6 retry then fired every 5 s with a break-out that found nothing to break in open
  terrain; each time the game task started over, so the wood search began again every few seconds ("[wander]
  neue Suche ab 32 -266") and the bot stood still for over 10 minutes. Fixed: a short retry only after a
  break-out that gained something (block gone, moved a block); otherwise the normal minute.
- **Portal goal was the upper portal cell** (run 17, no death, E1–E7 by 56 min): after the eyes were ready the
  bot turned back to the overworld and stood in front of its own portal; the goal was `(-2, 34, 1)`, the upper
  cell of the 2-high portal, two blocks above the bot on y=32. `EnterNetherPortalTask.standablePortal` accepted
  every portal block as a target. 35 `[stuck]` messages (U7.6 retries) found nothing to dig in open terrain,
  standstill after 10 minutes. Fixed by U7.7: only the lower cell (solid ground under it, no portal under it)
  counts as a goal.
- **No crafting table or planks in the Nether** (run 16, no death, E1–E5 by 34 min): the diamond pickaxe broke
  again (5 diamonds, 2 sticks, 0 planks, no table in the bag). U12.1 stayed quiet because its condition asks for a
  table or 4 planks; U7.6 retried every 10–17 s and dug the bot a few blocks out, but the game task stayed in
  "crafting table → planks → logs" with no log in reach until the standstill limit. Before a Nether trip the bot
  should take a crafting table (and some planks) along, then the spare pickaxe can be built there.
- **Wood for a new pickaxe in the Nether** (run 15, no death, E1–E7 by 41 min): the diamond pickaxe broke while
  travelling through the Nether and 4 diamonds were left. To craft a new one he needed a crafting table, 4 planks
  and a log; he fixed on a stem at (-197, 94, 379), 17 blocks above and 6 away, kept reporting "Trying out NEW
  pursuit / Destroy block ... Getting to block" without reaching it and stood still until the standstill limit.
  Not fixed yet. Facts gathered: he stood in a one-block-wide, two-block-high crevice in soul sand; digging out of
  such a crevice works in the lab ("Spalt", U7.5, 8 of 8). In the run the stuck chain reported only once in 11
  minutes ("[stuck] 60 s ohne Fortschritt - anderer Weg" at 21:03:08); 12 s later the gamer task started over
  ("Gamma set to 20.0" = new BeatMinecraftTask after the chain hand-back). Meanwhile "Failed to mine block ...
  Blacklist: Try n/4" repeated every few seconds over the same unreachable stems. He had 2 crimson and 1 oak
  plank, 2 sticks, no crafting table: one plank short of a table, and the logs were out of reach.
  Also: 3 of 14 eyes thrown to locate the stronghold left 11, one short of the 12 portal frames, so he went back
  to hunt pearls; a stock for the throws in advance would have kept E8 in reach.
- **Dragon fight** (run 6): The bot waits on a self-built tower up to height 105 for the dragon and falls off, once
  fatally. It did not use any of the 10 beds. Belongs to E10 and U11.3. It now destroys the crystals beforehand (E9),
  test with `python3 body/lab/end.py`.
- **Get a bow** (E9.1): With a bow all 10 crystals in the End fall in 2 to 3 minutes; without a bow it takes a good
  9 minutes. The bot now keeps bow and arrows, but does not acquire one yet. The kit check (E9.1) is green.
- **Path onto the island:** In one of 13 trials the bot fell into the void on the way from the start platform to the
  island.
- **Hits through walls:** While climbing, the bot hits crystals through obsidian and iron bars. A human cannot do that.
- **Eating under fire, rare death** (U1.2, "2 archers"): died once on 16.12., then 30 of 30; with the state before
  also 30 of 30. Cause unknown. The deaths on 20.12. ("1 archer") were a different bug in the retreat, which is fixed.
- **X-Ray:** The bot finds ores through walls. Runs are marked; it will be switched off after the first dragon.
- **Little data:** The bar is based on a handful of runs. Every night run makes it more reliable.
