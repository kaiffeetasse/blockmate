"""U7.13: Suche im Nether, wenn die Lohenruten schon da sind und noch kein Wirrwald gefunden ist.

run-37 (10 Minuten auf der Stelle, 343-mal "New searcher" fuer denselben Chunk): Kennt der Bot Ziegel der alten Festung,
laeuft er weg, denn er braucht sie nicht mehr. Kennt er keine, suchte er "Festung oder Wirrwald", fand die Festung und kehrte um.
Der Scanner merkt sich nur die 40 naechsten Ziegel: liegen die in entladenen Chunks, kennt er keine mehr, obwohl weiter weg
noch welche geladen sind. Hier: 80 Ziegel hinter ihm am Westende, dazu seitlich einer, der eine Chunkbreite laenger geladen bleibt.
"""
from __future__ import annotations

import itertools
import re
import time

from portal import BOT, NETHER, send, where

FLOOR = 100
WEST, EAST = -16, 271
FAR = 220            # Sichtweite sind 6 Chunks, die Kippstelle liegt bei x = 112 bis 128
TIMEOUT = 75         # 220 Bloecke dauern etwa 45 s
KIT = ("diamond_pickaxe", "diamond_sword", "blaze_powder 14", "cooked_beef 32", "cobblestone 64", "cobblestone 64",
       "bucket", "flint_and_steel")
ARMOR = (("head", "helmet"), ("chest", "chestplate"), ("legs", "leggings"), ("feet", "boots"))
# Baritone merkt sich erkundete Chunks. Jede Runde spielt darum in unbekanntem Gebiet.
LANES = itertools.count()


def near_forest(lab, z: int) -> bool:
    """Ein echter Wirrwald in Sichtweite des Gangs: dann geht er zu Recht dorthin."""
    for x in range(0, EAST + 1, 64):
        answer = lab.rc(f"execute in minecraft:the_nether positioned {x} {FLOOR} {z} run "
                        "locate biome minecraft:warped_forest")[0]
        found = re.search(r"\((\d+) blocks away\)", answer)
        if found and int(found[1]) < 144:
            return True
    return False


def is_loaded(lab, z: int) -> bool:
    return "passed" in lab.rc(f"execute in minecraft:the_nether if loaded {WEST} {FLOOR} {z} "
                              f"if loaded {EAST} {FLOOR} {z} if loaded 24 {FLOOR} {z + 64}")[0]


def past_the_fortress(lab) -> dict:
    return past(lab, next(z for z in (lane * 480 + 8 for lane in LANES) if not near_forest(lab, z)), "nether_bricks", KIT)


def past_the_forest(lab) -> dict:
    """U7.17 (run-44, 11 Minuten hin und her): umgekehrt. Perlen fertig, hinter ihm der Wirrwald, gesucht die Festung."""
    z = next(z for z in (lane * 480 + 8 for lane in LANES) if not near_forest(lab, z))
    return past(lab, z, "warped_nylium", tuple("ender_pearl 14" if item.startswith("blaze") else item for item in KIT))


def past(lab, z: int, block: str, kit: tuple[str, ...]) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "gamerule doMobSpawning false", f"{NETHER}forceload add {WEST} {z} {EAST} {z}",
           f"{NETHER}forceload add 24 {z + 64}")
    lab.wait(lambda: is_loaded(lab, z), 90, "Nether laedt nicht")
    lab.rc(f"{NETHER}fill {WEST} {FLOOR - 1} {z - 4} {EAST} {FLOOR + 6} {z + 4} minecraft:bedrock",
           f"{NETHER}fill {WEST + 1} {FLOOR + 1} {z - 2} {EAST - 1} {FLOOR + 4} {z + 2} minecraft:air",
           f"{NETHER}fill 0 {FLOOR + 1} {z - 2} 3 {FLOOR + 4} {z + 2} minecraft:{block}",
           f"{NETHER}setblock 24 {FLOOR} {z + 64} minecraft:{block}",
           f"clear {BOT}", f"effect clear {BOT}", f"{NETHER}tp {BOT} 8.5 {FLOOR + 1} {z}.5 -90 0")
    time.sleep(4)
    lab.rc(f"{NETHER}forceload remove all", "difficulty easy", *(f"give {BOT} minecraft:{item}" for item in kit),
           *(f"item replace entity {BOT} armor.{slot} with minecraft:diamond_{piece}" for slot, piece in ARMOR),
           f"item replace entity {BOT} weapon.offhand with minecraft:shield")
    deaths, start, best, turns, last, way = lab.deaths(BOT), time.time(), 0.0, 0, 8.5, 0
    send(lab, "@gamer")
    while time.time() - start < TIMEOUT and best < FAR and lab.deaths(BOT) == deaths:
        time.sleep(0.5)
        x = where(lab)[1][0]
        best = max(best, x)
        if abs(x - last) > 1:
            turns += way * (x - last) < 0
            way, last = (1 if x > last else -1), x
    seconds, died = round(time.time() - start, 1), lab.deaths(BOT) > deaths
    send(lab, "@stop")
    lab.rc("difficulty peaceful", f"execute in minecraft:overworld run tp {BOT} 0 -60 0", f"clear {BOT}",
           "gamerule doMobSpawning true")
    return {"ok": best >= FAR and not died, "best": round(best), "x": round(last), "turns": turns, "died": died,
            "seconds": seconds}


SCENES = {"Festung liegt hinter ihm": past_the_fortress}
FOREST = {"Wirrwald liegt hinter ihm": past_the_forest}
