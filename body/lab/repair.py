"""B13.3: Eine kaputte Spitzhacke am Amboss auf Zuruf reparieren."""
from __future__ import annotations

import re
import time

from talk import BOT, ask, prepare


def damage(lab) -> tuple[bool, int]:
    data = lab.rc(f"data get entity {BOT} Inventory")[0]
    has_item = 'id: "minecraft:iron_pickaxe"' in data
    match = re.search(r'"minecraft:damage":\s*(\d+)', data)
    return has_item, int(match[1]) if match else 0


def repair(lab) -> dict:
    kai = prepare(lab)
    lab.rc("setblock 5 -60 5 minecraft:anvil", f"xp set {BOT} 30 levels",
           f"give {BOT} minecraft:iron_pickaxe[damage=200]", f"give {BOT} minecraft:iron_ingot 4")
    time.sleep(1)
    heard, start = len(kai.heard), time.time()
    accepted = ask(kai, "reparier meine spitzhacke", "On it")
    done = kai.wait_for("Repaired", 60, heard)
    time.sleep(1)
    has_item, left = damage(lab)
    ok = has_item and left == 0
    return {"ok": accepted is not None and done is not None and ok, "accepted": accepted,
            "done": done is not None, "damage": left, "seconds": round(time.time() - start, 1)}


SCENES = {"Reparieren": repair}
