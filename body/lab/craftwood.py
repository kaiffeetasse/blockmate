"""E1.3: from logs he crafts planks, sticks, a crafting table and a wooden pickaxe.

The bot gets three oak logs in an empty flat world (no table, no tools). The server counts:
planks, sticks and the table are seen in the inventory, the table ends up placed in the world,
and the wooden pickaxe is in the inventory.
"""
from __future__ import annotations

import time

from stuck import order, state, stop
from talk import amount

BOT = "LabBot"
GROUND = -60


def craft(lab) -> dict:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -12 -61 -12 12 -61 12 minecraft:grass_block",
           "fill -12 -60 -12 12 -55 12 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0",
           f"give {BOT} minecraft:oak_log 3", f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(1)
    deaths, start = lab.deaths(BOT), time.time()
    order(lab, "get wooden_pickaxe 1")
    seen = {"planks": 0, "sticks": 0, "table": 0}
    made = False
    while time.time() - start < 120 and not made and lab.deaths(BOT) == deaths:
        time.sleep(0.25)
        seen["planks"] = max(seen["planks"], amount(lab, BOT, "oak_planks"))
        seen["sticks"] = max(seen["sticks"], amount(lab, BOT, "stick"))
        seen["table"] = max(seen["table"], amount(lab, BOT, "crafting_table"))
        made = amount(lab, BOT, "wooden_pickaxe") > 0
    time.sleep(1)
    pos = state(lab).get("pos") or [0, GROUND, 0]
    px, py, pz = (round(v) for v in pos)
    table_block = any("passed" in lab.rc(f"execute if block {x} {y} {z} minecraft:crafting_table")[0]
                      for x in range(px - 4, px + 5) for z in range(pz - 4, pz + 5)
                      for y in range(py - 1, py + 2))
    died = lab.deaths(BOT) > deaths
    health = lab.number(BOT, "Health")
    return {"ok": made and not died and seen["planks"] > 0 and seen["sticks"] > 0
            and (seen["table"] > 0 or table_block),
            "made": made, "died": died, "health": round(health, 1), "planks": seen["planks"],
            "sticks": seen["sticks"], "table": seen["table"], "table_block": table_block,
            "pos": [px, py, pz], "seconds": round(time.time() - start, 1)}


SCENES = {"Aus Baumstaemmen": craft}
