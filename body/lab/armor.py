"""U12.4: ein zweites, gleiches Rüstungsteil im Inventar hält den Bot nicht auf (Stillstand in Lauf 5)."""
from __future__ import annotations

import math
import re
import time

import portal
from portal import BOT, FLOOR, NETHER, TARGET, send, where

TIMEOUT = 90
AWAY = 10             # so weit muss er vom Start wegkommen
KIT = ("diamond_pickaxe", "diamond_sword", "shield", "flint_and_steel", "water_bucket", "bread 32")


def judge(worn: bool, track: list[list[float]]) -> dict:
    """Grün: ein Teil sitzt, und der Bot ist trotz des zweiten losgelaufen."""
    moved = round(max((math.dist(track[0], pos) for pos in track), default=0), 1)
    return {"ok": worn and moved > AWAY, "worn": worn, "moved": moved}


def wears(lab, slot: int, item: str) -> bool:
    return f"minecraft:{item}" in lab.rc(f"data get entity {BOT} Inventory[{{Slot:{slot}b}}].id")[0]


def scene(item: str, slot: int, count: int, nether: bool):
    def play(lab) -> dict:
        send(lab, "@stop")
        lab.rc("difficulty peaceful", f"clear {BOT}")
        if nether:
            portal.room(lab)
            lab.rc(f"{NETHER}tp {BOT} {TARGET + 5} {FLOOR + 1} {TARGET}")
        else:
            lab.rc(f"execute in minecraft:overworld run tp {BOT} 0 -60 0")
        dimension = "the_nether" if nether else "overworld"
        lab.wait(lambda: where(lab)[0] == dimension, 20, f"Bot ist nicht in {dimension}")
        lab.rc(*(f"give {BOT} minecraft:{part}" for part in (*KIT, *[item] * count)))
        time.sleep(5)
        send(lab, "@gamer")
        start, track, worn = time.time(), [where(lab)[1]], False
        while time.time() - start < TIMEOUT and not judge(worn, track)["ok"]:
            time.sleep(0.5)
            worn = worn or wears(lab, slot, item)
            track.append(where(lab)[1])
        send(lab, "@stop")
        return {**judge(worn, track), "seconds": round(time.time() - start, 1)}
    return play


SCENES = {"zwei Goldhelme im Nether": scene("golden_helmet", 103, 2, nether=True),
          "zwei Diamantbrustplatten": scene("diamond_chestplate", 102, 2, nether=False)}
# Gegenprobe, zählt nicht: mit nur einem Teil ging es schon immer.
CONTROL = {"ein Goldhelm im Nether": scene("golden_helmet", 103, 1, nether=True),
           "eine Diamantbrustplatte": scene("diamond_chestplate", 102, 1, nether=False)}

# U12.2: immer die beste Ruestung tragen - ohne Auftrag, im Leerlauf.
SLOTS = {"helmet": 103, "chestplate": 102, "leggings": 101, "boots": 100}
BETTER = {"helmet": ("leather_helmet", "diamond_helmet"), "chestplate": ("leather_chestplate", "iron_chestplate"),
          "leggings": ("leather_leggings", "diamond_leggings"), "boots": ("leather_boots", "iron_boots")}
BEST = {"helmet": "diamond_helmet", "chestplate": "iron_chestplate", "leggings": "diamond_leggings",
        "boots": "iron_boots"}
BEST_TIMEOUT = 60


def best_armor(lab) -> dict:
    """Er traegt Leder und hat Besseres im Gepaeck: nach dem @idle zieht er es von selbst an."""
    from portal import send
    from talk import BOT, prepare
    prepare(lab)
    lab.rc(*(f"item replace entity {BOT} armor.{piece} with minecraft:{worn}"
             for piece, (worn, _) in BETTER.items()))
    lab.rc(*(f"give {BOT} minecraft:{best}" for best in BEST.values()))
    time.sleep(1)
    send(lab, "@idle")
    start, got = time.time(), {}
    while time.time() - start < BEST_TIMEOUT:
        time.sleep(0.5)
        got = {piece: wears(lab, SLOTS[piece], item) for piece, item in BEST.items()}
        if all(got.values()):
            break
    dump = lab.rc(f"data get entity {BOT} Inventory")[0]
    send(lab, "@stop")
    slots = {int(s): i for i, s in re.findall(r'id: "minecraft:(\w+)"[^{}]*Slot: (-?\d+)b', dump)}
    return {"ok": all(got.values()), **got, "slots": slots, "seconds": round(time.time() - start, 1)}


SCENES_BEST = {"beste Ruestung an": best_armor}
