"""U9.2: eine Nacht draussen ohne Schaden. Kein Bett, Bloecke im Gepaeck: er mauert sich ein,
wartet bis zum Morgen und kommt unversehrt heraus. Die Zombies stehen weit genug weg, dass er
vor ihnen fertig ist, und kommen erst an die Mauer, wenn sie schon steht.
"""
from __future__ import annotations

import math
import re
import time

from portal import BOT, send, where

GROUND = -60
TIMEOUT = 130
WALL_BLOCKS = 8       # vier Seiten, zwei hoch
AWAY = 20             # so weit weg stehen die Zombies, wenn die Nacht beginnt
DUSK = 21400          # 80 Sekunden bis zum Morgengrauen, laenger als die Stuck-Frist von 60 s
ZOMBIES = ((32, 0), (-20, 0), (0, 20), (0, -20))


def wall_around(lab, pos) -> int:
    x, y, z = math.floor(pos[0]), math.floor(pos[1] + 0.01), math.floor(pos[2])
    count = 0
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for dy in (0, 1):
            line = lab.rc(f"execute if block {x + dx} {y + dy} {z + dz} minecraft:cobblestone")[0]
            if "passed" in line:
                count += 1
    return count


def time_of_day(lab) -> int:
    return int(re.search(r"(\d+)", lab.rc("time query daytime")[0]).group(1))


def day(lab) -> bool:
    now = time_of_day(lab)
    return now < 13000 or now >= 23000


def judge(walled: bool, died: bool, dawn: bool, hits: int, min_health: float, stuck: bool) -> dict:
    ok = walled and not died and dawn and hits == 0 and min_health >= 20.0 and not stuck
    return {"ok": ok, "walled": walled, "died": died, "dawn": dawn, "hits": hits,
            "min_health": round(min_health, 1), "stuck": stuck}


def night_outdoors(lab) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "kill @e[type=item]", f"clear {BOT}",
           "gamerule doDaylightCycle false", "time set 6000", "gamerule doMobSpawning false",
           "gamerule naturalRegeneration true", "gamerule keepInventory true", "effect clear @a",
           f"fill -40 {GROUND - 1} -40 40 {GROUND - 1} 40 minecraft:grass_block",
           f"fill -40 {GROUND} -40 40 {GROUND + 5} 40 minecraft:air",
           f"tp {BOT} 0 {GROUND} 0 0 0")
    time.sleep(1)
    lab.rc(f"give {BOT} minecraft:cobblestone 32", f"give {BOT} minecraft:cooked_beef 16",
           f"give {BOT} minecraft:diamond_pickaxe 1")
    time.sleep(1)
    deaths, mark, start = lab.deaths(BOT), lab.mark(), time.time()
    send(lab, f"@goto 100 {GROUND} 0")
    time.sleep(0.8)
    lab.rc("gamerule doDaylightCycle true", "difficulty easy", f"time set {DUSK}")
    x, y, z = (math.floor(v) for v in where(lab)[1])
    lab.rc(*[f"summon minecraft:zombie {x + dx} {GROUND} {z + dz} {{PersistenceRequired:1b}}"
             for dx, dz in ZOMBIES])
    walled = dawn = died = False
    min_health = 20.0
    while time.time() - start < TIMEOUT:
        time.sleep(0.25)
        died = lab.deaths(BOT) > deaths
        if died:
            break
        min_health = min(min_health, lab.number(BOT, "Health"))
        if not walled and wall_around(lab, where(lab)[1]) >= WALL_BLOCKS:
            walled = True
        if day(lab):
            dawn = True
            break
    lines = lab.lines(mark)
    hits = sum("[dmg]" in line for line in lines)
    stuck = any("[stuck]" in line for line in lines)
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set 6000", "gamerule doDaylightCycle false")
    return {**judge(walled, died, dawn, hits, min_health, stuck), "seconds": round(time.time() - start, 1)}


SCENES = {"Nacht draussen": night_outdoors}
