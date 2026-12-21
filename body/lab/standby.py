"""B25: ohne Auftrag wehren, essen, Feld und Baumfarm bewirtschaften. Gemessen wird auf dem Server."""
from __future__ import annotations

import time

from chestlook import items
from forest import clear, is_log, is_sapling
from talk import BOT, amount, ask, prepare, restart_brain
from wait import soon

CHEST = (8, -60, 6)
CROPS = [(x, z) for x in (4, 5, 6) for z in (5, 6, 7)]


def reached(ready, seconds: float) -> bool:
    return soon(ready, seconds) is not None  # 0.0 Sekunden zaehlen auch


def alone(setup, check):
    """Das Labor laeuft sonst ohne Leerlauf. Nach "stopp" haelt er Ruhe, darum startet das Gehirn neu."""
    def scene(lab) -> dict:
        prepare(lab)
        setup(lab)
        lab.idle = True
        restart_brain(lab)
        start = time.time()
        try:
            return {**check(lab), "seconds": round(time.time() - start, 1)}
        finally:
            lab.idle = False
            restart_brain(lab)
            clear(lab)
            lab.rc("difficulty peaceful", "gamerule doMobSpawning true", "time set day")
    return scene


def block(lab, x: int, y: int, z: int, what: str) -> bool:
    return "passed" in lab.rc(f"execute if block {x} {y} {z} minecraft:{what}")[0]


def stored(lab, item: str) -> int:
    return sum(count for _, count, name in items(lab, CHEST) if name == item)


def danger(lab) -> None:
    lab.rc("gamerule doMobSpawning false", "difficulty normal", f"give {BOT} minecraft:iron_sword",
           f"effect give {BOT} minecraft:hunger 100 120 true")


def fights_and_eats(lab) -> dict:
    """Voll gesund isst er erst ab halbem Hunger. Gezaehlt wird darum, was an Essen fehlt."""
    deaths = lab.deaths(BOT)
    ate = reached(lambda: amount(lab, BOT, "cooked_beef") < 16, 90)
    lab.rc(f"effect clear {BOT}")
    lab.rc('summon minecraft:zombie 6 -60 0 {Tags:["idle"],PersistenceRequired:1b,'
           'ArmorItems:[{},{},{},{id:"minecraft:leather_helmet",count:1}]}')
    killed = reached(lambda: "passed" not in lab.rc("execute if entity @e[tag=idle]")[0], 60)
    died = lab.deaths(BOT) - deaths
    return {"ok": ate and killed and not died, "ate": ate, "killed": killed, "died": died,
            "food": lab.number(BOT, "foodLevel"), "health": lab.number(BOT, "Health")}


def field(lab, chest: bool = True) -> None:
    """Weizen und Karotten reif, eine Pflanze noch nicht, ein Beet leer. Fuenf Weizen gehoeren ihm schon."""
    lab.rc("fill 4 -61 5 6 -61 7 minecraft:farmland[moisture=7]", "setblock 3 -61 6 minecraft:water",
           "fill 4 -60 5 5 -60 7 minecraft:wheat[age=7]", "fill 6 -60 5 6 -60 7 minecraft:carrots[age=7]",
           "setblock 4 -60 5 minecraft:wheat[age=2]", "setblock 5 -60 6 minecraft:air",
           f"give {BOT} minecraft:wheat 5")
    if chest:
        lab.rc("setblock {} {} {} minecraft:chest".format(*CHEST))


def tends(lab) -> dict:
    stocked = reached(lambda: stored(lab, "wheat") >= 4 and stored(lab, "carrot") >= 1, 150)
    planted = sum(block(lab, x, -60, z, "wheat") for x in (4, 5) for z in (5, 6, 7)), \
        sum(block(lab, 6, -60, z, "carrots") for z in (5, 6, 7))
    own = amount(lab, BOT, "wheat")
    return {"ok": stocked and planted == (6, 3) and own == 5, "chest": items(lab, CHEST), "planted": planted, "own": own}


def trees(lab) -> None:
    clear(lab)
    lab.rc("setblock {} {} {} minecraft:chest".format(*CHEST), f"give {BOT} minecraft:iron_axe",
           "fill 12 -60 2 12 -57 2 minecraft:birch_log")  # ein Pfeiler, kein Baum
    for x, z in ((4, 6), (8, 10), (12, 8)):
        lab.rc(f"place feature minecraft:birch {x} -60 {z}")


def fells(lab) -> dict:
    spots = [(x, z) for x, z in ((4, 6), (8, 10), (12, 8)) if is_log(lab, x, z)]
    stocked = reached(lambda: stored(lab, "birch_log") >= 9, 340)
    young = [spot for spot in spots if is_sapling(lab, *spot)]
    pillar = all(block(lab, 12, y, 2, "birch_log") for y in range(-60, -56))
    return {"ok": len(spots) == 3 and stocked and young == spots and pillar, "trees": spots, "replanted": young,
            "pillar": pillar, "chest": items(lab, CHEST)}


def house(lab) -> None:
    field(lab, chest=False)
    lab.rc("fill 7 -60 4 7 -58 8 minecraft:oak_planks", "setblock {} {} {} minecraft:chest".format(*CHEST))


def respects(lab) -> dict:
    time.sleep(80)
    ripe = sum(block(lab, x, -60, z, "wheat[age=7]") or block(lab, x, -60, z, "carrots[age=7]") for x, z in CROPS)
    return {"ok": ripe == 7 and not items(lab, CHEST), "ripe": ripe, "chest": items(lab, CHEST)}


def order_first(lab) -> dict:
    started = reached(lambda: sum(block(lab, x, -60, z, "wheat[age=7]") or block(lab, x, -60, z, "carrots[age=7]")
                               for x, z in CROPS) < 7, 90)
    kai = lab.kai
    heard = len(kai.heard)
    accepted = ask(kai, "komm her", "On it", 3)
    came = kai.wait_for("Completed", 30, heard)
    return {"ok": started and accepted is not None and came, "started": started, "accepted": accepted, "came": came}


SAFE = {"Zombie und Hunger": alone(danger, fights_and_eats)}
FIELD = {"Feld mit Truhe": alone(field, tends), "Truhe im Haus bleibt": alone(house, respects),
         "Auftrag geht vor": alone(field, order_first)}
TREES = {"Baumfarm mit Truhe": alone(trees, fells)}
