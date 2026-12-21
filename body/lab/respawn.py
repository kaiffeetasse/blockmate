"""U5.2: mit Ausruestung gestorben: zuruecklaufen, alles einsammeln, anziehen.
U5.3: ohne laufenden Auftrag gestorben: von selbst wieder aufstehen."""
from __future__ import annotations

import re
import time

from portal import BOT, send, where
from talk import amount
from wear import worn

TIMEOUT = 15


def die_idle(lab) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "gamerule doImmediateRespawn false",
           f"tp {BOT} 0 -60 0 0 0")
    time.sleep(1)
    deaths = lab.deaths(BOT)
    lab.rc(f"kill {BOT}")
    start, died, alive = time.time(), False, False
    while time.time() - start < TIMEOUT and not alive:
        time.sleep(0.3)
        died = died or lab.deaths(BOT) > deaths
        alive = died and lab.number(BOT, "Health") > 0
    seconds = round(time.time() - start, 1)
    return {"ok": died and alive, "died": died, "alive": alive, "seconds": seconds}


SCENES = {"ohne Auftrag gestorben": die_idle}


BACK_TIMEOUT = 40


def back_for_items(lab) -> dict:
    """U5.2: stirbt mit Diamant-Zeug, steht am Spawn wieder auf und muss alles zurueckholen und anziehen."""
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", f"clear {BOT}",
           "fill -25 -61 -25 25 -61 25 minecraft:stone", "fill -25 -60 -25 25 -55 25 minecraft:air",
           "gamerule doImmediateRespawn false", "gamerule keepInventory false",
           "setworldspawn 0 -60 0", f"effect clear {BOT}",
           f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"give {BOT} minecraft:diamond_sword", f"give {BOT} minecraft:diamond_pickaxe",
           f"item replace entity {BOT} armor.chest with minecraft:diamond_chestplate",
           f"tp {BOT} 12 -60 0 0 0")
    time.sleep(1)
    send(lab, "@gamer")
    time.sleep(3)
    deaths = lab.deaths(BOT)
    _, spot = where(lab)
    had = {"sword": amount(lab, BOT, "diamond_sword"), "pickaxe": amount(lab, BOT, "diamond_pickaxe"),
           "chestplate": amount(lab, BOT, "diamond_chestplate"), "worn": worn(lab, "diamond_chestplate")}
    lab.rc(f"kill {BOT}")
    time.sleep(1)
    drops = re.search(r"count: (\d+)", lab.rc("execute if entity @e[type=minecraft:item]")[0])
    start, alive = time.time(), False
    while time.time() - start < 20 and not alive:
        time.sleep(0.3)
        alive = lab.deaths(BOT) > deaths and lab.number(BOT, "Health") > 0
    result = {"ok": False, "alive": alive, "sword": 0, "pickaxe": 0, "chestplate": 0, "worn": False}
    while alive and time.time() - start < 20 + BACK_TIMEOUT:
        time.sleep(0.5)
        have = {"sword": amount(lab, BOT, "diamond_sword"), "pickaxe": amount(lab, BOT, "diamond_pickaxe"),
                "chestplate": amount(lab, BOT, "diamond_chestplate")}
        result = {"ok": min(have.values()) >= 1 and worn(lab, "diamond_chestplate"), "alive": alive, **have,
                  "worn": worn(lab, "diamond_chestplate")}
        if result["ok"]:
            break
    send(lab, "@stop")
    return {**result, "had": had, "drops": int(drops[1]) if drops else 0,
            "seconds": round(time.time() - start, 1), "spot": [round(spot[0], 1), round(spot[2], 1)]}


BACK = {"zurueck zum Todesort": back_for_items}
