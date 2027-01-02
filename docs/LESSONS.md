# What we learned from the old project

From 6 to 15 December 2026 our own bot ran here: own server mod, own client, Python tools, hourly agents.
It was replaced by [AltoClef in the `body/` folder](../body/README.md). This is what remains.
The old state is saved as a tag, see [below](#where-the-old-code-lives).

## Why we started over

- After nine days the own bot managed 9 to 10 of 13 basic tasks. AltoClef reached the End on the second attempt.
- An LLM that controls every single step is too expensive and too slow. It should plan, not run.
- A lot of work went into a single world: coordinates, tunnels, portal plans. None of it helped in the next one.

## Checking

| Rule | What happened |
|---|---|
| **Only the server counts as proof** | The agent reported "shelter built and verified". None stood; its samples had hit natural rock |
| **Measure growth, not stock** | A test passed without any action because wood and sword were already in the inventory |
| **Every measurement needs a counter-check** | "783 of 783 solid" for an area with a known cave: the measuring device was blind |
| **No answer is not a no** | Unloaded areas and empty answers were read as "there is nothing" |
| **Check families** | Oak wood was required, the world was a spruce forest. Check endings like `_log` |
| **Check the result, not the shape** | A dirt hole passed as a "hut": roof closed, walls closed. Nothing was built |
| **Can the test ever pass?** | Fight tests ran on `peaceful`. No monster appears there |
| **On `peaceful` nothing hurts** | A bot blew itself up next to a crystal and had full 20 health afterwards. On `easy` it had 15 |
| **Always fresh test world** | The old test world was felled empty and hollowed out. The bot's cached map must go too |
| **Measure the delivery at the receiver too** | "Brought 5 dirt", but the player had 0: thrown too far and in the wrong direction |
| **Count setup failures separately** | "Server was gone" is not a failure of the bot |
| **Put `ok` last in a result** | `{"ok": ..., **still}`: `still` had its own `ok` and overwrote it. B12.2 "nein" stayed green with both answers missing |
| **Drop, then look again** | "Give me everything": the bot threw its food down, noticed it had no provisions and picked it up again. It still reported "Completed" |
| **"Flaky" can be a real bug** | `U1.2` died rarely and was green on the repeat. Only the second run was ever hit: the retreat from the first one was still running. Log the state, do not just repeat |
| **Never let an agent phrase times and evidence** | An agent invented times and a commit. Both come from command output |

## Playing

On the right is the test from the [skilltree](skilltree/survival.md) that guards the rule.

| Rule | Test |
|---|---|
| Lava and water flow into every freshly dug cell, including your own. Seal open sides immediately. This cost several full inventories | `U4.3` |
| A place to stand needs solid ground. "Air" above lava is not | `U4.1` |
| A retreat blocked eating: food was not recounted while defending, and he kept tearing down his wall at 1 health. And every second retreat never started, because both tasks counted as equal | `U2.2` |
| He lay dead on the server for two days while the page said "playing": respawning was a chain, and without a running order no chain is asked. "On the server" is not "alive", check the health | `U5.3` |
| A task is not ticked while another chain steers, and `onStart` runs again after every interruption. Never detect a one-time event like a death only by polling in `onTick`, never reset state in `onStart` | `U5.4`, `U5.5` |
| Anything that just stands there counts as stuck after 60 seconds, and `StuckChain` digs its way out. An idle task must call `signalNextTaskToBeIdleTask()` first | `B25.2` |
| `BLOCKMATE_BUDGET_USD` is a limit for the whole day. A small lab budget is already spent by earlier runs, the model is then never asked and the scene still looked green. Check for tokens > 0 | `A2` |
| The top of a tree hangs in the air once the lower logs are gone. From the side he never gets there without blocks, from directly below he reaches 6 blocks up | `B4.2`, `B25.4` |
| Saplings land on top of the crown. "Pick up" then runs for minutes and even wants a pickaxe. Break the leaves below and they fall down | `B25.4` |
| A list of blocks to break must check the block each time, not only "not air": he cut down the sapling he had just planted on the stump | `B25.4` |
| Breaking out sideways without looking down killed him: run 11, fortress bridge, 23 blocks down. Only break out where there is ground at most 2 blocks lower | `U7.3` |
| "Progress" by inventory must count items per kind. Moving them between slots looked like progress, and run 11 stood still for 12 minutes | `U7.2` |
| While the server hangs, the client walks on through blocks only it has broken and sees itself at the goal. A `goto` was "done" and the bot stood in the pool. Ask the server after arriving, its answer comes after any correction | `U7.10` |
| Never compare two compass angles with `<`: they jump from +180 to -180 degrees in the north. With a stronghold due north a good eye throw was rejected and one more eye spent. Compute the crossing and check that it lies ahead | `E8.1` |
| `setblock end_portal_frame` faces north by default. A ring with all twelve eyes but frames not all facing inward stays inactive and no portal blocks appear; the lab scene has to set `facing` per side | `E8.3` |
| In a lab scene read one state with one query. "Is it alive?" and then "how much health?" aborts the lab when it dies in between | `U13.3` |
| Baritone's builder reads a step after the end of the path and crashes the whole game (full run, after 28 min). `BuilderPathEndMixin` skips it; a random crash is proven by building its state in the lab, not by waiting for it | full run 2026-12-30 |
| While bridging, Baritone hangs over the edge sneaking. If a task drops the way at that moment, all keys are released and he slides off. A lab scene with one fixed goal never showed it; changing the goal halfway did | `U4.5` |
| Sneaking never steps over an edge. "Sneak out of the portal first, then place the floor" waited 10 minutes for the floor that was missing (run 33). Place it from inside | `U7.11` |
| A defence task that stays set after defence stepped back still blocks eating: run 11, 1.6 health and four kinds of food for three minutes | `U8.4` |
| Without a running order the TaskRunner asks no chain, not even eating. A lab scene without an order is red for the wrong reason. Also check that a scene really starts what it tests: a zombie behind glass never started the defence | `U8.4` |
| A search that starts at a block must also check that block. `Forester.next` left out the log it was aiming at, jumped upwards and then moved to the next tree | `B4.5` |
| An ability with many lab tests is not a shared file. `affected.py` counted the expanded lab tests, and "B4" with four tests fell back to the smoke tests | `B4` |
| Water with a steep bank was a trap for the old bot. AltoClef digs its way up a dirt bank 3 blocks high, with bare hands in up to 35 s. Not tested: a stone bank without a pickaxe | `U11.4` |
| Without a pickaxe the path search from deep in the rock ends after 2 s without a path, and he stands still (run 39). Aim for the block right above him instead, step by step. A lab scene for this needs a wide cave, in a narrow block of stone the search is done in time | `U7.14` |
| The server never sends the client the height map `MOTION_BLOCKING_NO_LEAVES`, its value there is unreliable. With it he mostly did not start digging, or kept climbing far above the surface. Use `MOTION_BLOCKING` and look at the blocks | `U7.14` |
| Baritone does not know mud: it is slightly lower than a full block and counted as no floor, so in a mangrove swamp there was no path anywhere. And leaves standing in water counted as water, he swam against them forever. `SwampPathMixin` corrects both (run 40) | `U7.15` |
| When the path search gives up after exactly as many nodes as the pond has blocks, it is not slow, it is locked in. Look for a block it does not know | `U7.15` |
| A portal is used in both directions. The guard for "before the Nether" also fired on the way home and put the eyes into a chest in the Nether (run 41). Check the dimension, not only the task | `U6.5` |
| Two rules that both claim the hand undo each other every tick: sparing the worn pickaxe kept throwing out food and sword (run 42). Put a spare tool into the hotbar, not into the hand | `U8.6` |
| Eating, drinking and blocking slow him to a fifth. Never hold right click while fleeing, least of all in lava (run 42: 10 s on the spot, dead) | `U4.6` |
| The same search from the same place fails the same way. After a few failures change the place, not only the timer (run 43) | `U7.16` |
| A bug between two goals usually has a mirror image. `U7.13` was fixed for one direction only, run 44 ended on the other | `U7.17` |
| Baritone swims at the surface and never dives. A goal under the sea floor has no path, no matter how long it searches: sink, dig in, close the hole above the head | `E8.6` |
| A wall with a mob standing in one cell stays open there, and eating behind it is deadly. Against melee mobs go up, three blocks are enough | `U2.6` |
| Two distances for the same thing need a gap in the right direction: he counted enemies up to 26 blocks but fled only 24, and stood between them for 9 min | `U2.7` |
| Turning back by health is too late when the way back costs health too. Turn back by the time lost, while the air still lasts | `E8.6` |
| Before calling a replay "stuck", check that it was not just cut off: the first path search took a minute of a 75 s window | `E8.6` |
| Calculate how many pickaxes digging needs before starting. A stone one lasts 131 blocks | `U12.3` |
| Obsidian only forms from lava **sources**. A basin with 25 lava blocks had exactly one | `E5.1` |
| Keep at least 3 blocks distance when pouring, behind a corner. Check line of sight first, not just distance | `E5.2` |
| The next search hit is often the unreachable one, e.g. under stone or water | `E1.1` |
| Pillars in mines and shipwrecks are also logs. With more than 3 blocks of dirt or water above, it is not a tree. Not in the Nether | `E1.1` |
| Turning around and throwing in the same moment throws in the old direction. Look first, wait a few ticks, then throw | `B15.3` |
| The server kicks players who chat too fast: 20 points per message, 1 point back per tick, stop at 200 | `B16.2` |
| After a kick Minecraft stays in the menu, and it does not write the reason for a refusal to the log. The brain restarts it and asks the server itself | `test_game.py` |
| If items disappear on delivery, the bot may also have died. If its position jumps far away at the same moment, it does not count as delivered | `test_worker.py` |
| "STOOOPPP" and "no, leave it" are also stop. What should stop must never ask a model first | `B16.1` |
| Always fell whole trees and collect loot immediately | `E1.2` |
| Dirt can only be dug when there is air above it. Remove grass and snow first | `M4.2` |
| Since 1.18 monsters spawn in the overworld only at block light 0, no longer up to 7. A torch therefore protects 13 steps, not 6. The first torch plan placed three times as many as needed | `B14.1` |
| Reuse the crafting table. Tools are used, not consumed, so plan for one | `E1.3` |
| A house is finished when floor, walls, roof, door and light are right and nothing floats | `B11.3` |
| Baritone does not place doors or wall torches ("Missing materials"). The body places them itself: view direction decides where door and stairs face, the clicked face the half, and log axis the axis | `B11.1` |
| When placing, the server only checks reach, not sight. If the bot stands in the target cell itself, it fails | `B11.2` |
| From its own roof Baritone finds no way down mid-build, cause open. The body walks to the next edge and jumps | `B11.4` |
| Never put scaffolding in plan cells or in the interior: Baritone places it on the next path or locks itself out. At the end the bot removes it itself from the ground | `B11.4` |
| Protection rules for Baritone belong in the default behaviour state. Set only in settings, they are gone after the first `pop()` | `B19.2` |
| Never break other people's builds. What the bot built itself it must still know after a restart | `B19.1` |
| The server ignores a recipe-book click for a recipe the player has not unlocked yet. No error, it just waits forever ("make me 8 torches" without ever having had a stone pickaxe). Then craft by hand | `survey.py --only craft-torch` |
| A chest window opens empty, its contents arrive later. Until then every slot looks free and a click swaps items instead of adding them. Wait until the server has sent the contents | `B20.3` |
| When counting what went into a chest, count only chest slots. Wood laid into the crafting grid counted too, and the order was "done" before anything was in the chest | `B20.3` |
| For Minecraft a chest is not a full block. Code that remembers "what I placed" via `isSolidBlock` forgets chests, and the bot then treats its own chest as someone else's | `B20.3` |
| If he crafts something on the way, the stock changes for other reasons. Measure the result itself (what is in the chest), not what is missing from the inventory | `test_worker.py` |
| An open question must not swallow the next sentence. After a blueprint search without a match every further order was added to the search, and the bot did nothing else | `test_worker.py` |
| Whoever starts a task and the task itself need the same rule for "done". The night rule said sleep during a thunderstorm by day, the sleep task was finished at once by day, and the two took turns every tick: the bot stood still, without a message | `U9.4` |
| `isEqual` of a task must check the class. With `return true` a finished task counts as every other one: it is never replaced, and the chain keeps its priority without doing anything. In the log: `[still]` with `tasks=[]` | `U2.5` |
| "Not found" from the block scanner does not mean "not there": it keeps the 40 nearest blocks of a kind, even from unloaded chunks. Two rules that ask scanner and chunk search for the same thing can contradict each other at the edge of view | `U7.13` |
| A chain keeps its task between two dangers. If the task calls itself finished by an old goal, it is never run again and the bot stands still. Lab scenes that play a danger only once do not show this | `E10.6` |
| A chain with priority needs its own way out. `StuckChain` only watches the order, so a bed out of reach held the bot from dusk to dawn | `U9.4` |
| Danger comes before work, in the same moment. Code in the body decides that, never a model on the network | `U3.1` |

Knowledge about ores, light, building style, redstone, potions and farms: [GAME_KNOWLEDGE.md](GAME_KNOWLEDGE.md).

## Cost

Measured on 8 December with `deepseek-chat`:

| Task | Tokens |
|---|---|
| Collect 10 wood, LLM controls every step | 28,000 |
| 8 torches | 305,000 |
| Stone pickaxe | 623,000 |
| **Mine 10 stone, bot gets stuck, nobody notices** | **3,900,000** (0.69 USD, not a single stone) |
| Collect 20 wood, finished program | **0** |

It follows:

1. **Without LLM first.** Everything that can be written as a rule is code.
2. **Measure progress.** If inventory, position and goal do not change three times, abort and report (`B17.3`).
3. **At most 15 tools** for small models, otherwise they choose wrong.
4. **Waiting needs its own tool.** Otherwise the model asks every two seconds whether the wheat is ripe.
5. **Track spend; cap only if wanted.** Budget is information by default, `BLOCKMATE_BUDGET_USD` sets a hard limit. Which model for what is in [MODELS.md](MODELS.md).

## Agents working alone

- **Only one at a time.** Two runs on the same machine interfere with world, client and git.
- **Stage deliberately**, never `git add -A`. That once included 174 lines of someone else's unfinished work.
- **Check after every pull.** A merge without conflicts removed `import os`, after which nothing ran anymore.
- **Logs do not belong in the repo.** Otherwise the folder is never clean and `git pull` aborts.
- **Read the cause before a restart.** With an expired login a watchdog restarted the client every 13 minutes.
- **Memory limit at least 2 GB above the Java heap**, otherwise the system kills the client without a message.
- **Hourly is too often.** Seven schedules ran against a shared lock. Better once a day thoroughly.

## Where the old code lives

Everything is in tag `old-project`. List and view a file:

```bash
git ls-tree --name-only old-project
git show old-project:README.md
```

| Needed for | Look there |
|---|---|
| Order book, web UI (step 4) | `web/src/components/` (map, inventory, log), `web/src/lib/live-hub.ts` |
| Chat in game (B15 to B17) | `scripts/chat_agent.py`, `scripts/connector_agent.py` |
| Check house (B11) | old house acceptance script with tests |
| Sign-in with Microsoft account (step 5) | `scripts/mc_token.py`, `scripts/launch_fabric.py` |
| Services on Linux | `ops/`, `deploy/systemd/` |

The earlier, detailed docs (2,500 lines of individual findings) were removed earlier:
`git show 1c5f745^:docs/LEARNINGS.md`.
