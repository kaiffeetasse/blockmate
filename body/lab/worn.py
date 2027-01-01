"""U8.6: fast kaputte Eisenhacke in der Schnellleiste (run-42).

Der Auftrag schont sie und nahm dafuer jeden Tick die Steinhacke in die Hand. Essen und Schwert kamen nie dran: er hob
10 Minuten lang nur den Schild, hungerte mit sieben Mahlzeiten im Gepaeck und stand neben Schafen. Der Server zaehlt.
"""
from __future__ import annotations

import re
import time

from portal import send
from stuck import stop
from talk import amount

BOT = "LabBot"
GROUND = -60


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doMobSpawning false",
           "fill -16 -61 -16 16 -61 16 minecraft:grass_block", "fill -16 -60 -16 16 -52 16 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def gear(lab) -> None:
    """Wie im Lauf: Eisenhacke mit 25 von 250 Schlaegen in der Leiste, die Steinhacke hinten im Rucksack."""
    lab.rc(f"item replace entity {BOT} hotbar.0 with minecraft:iron_pickaxe[damage=225]",
           f"item replace entity {BOT} inventory.0 with minecraft:stone_pickaxe",
           f"item replace entity {BOT} inventory.1 with minecraft:stone_sword",
           f"item replace entity {BOT} inventory.2 with minecraft:stone_axe",
           f"item replace entity {BOT} inventory.3 with minecraft:cobblestone 64",
           f"item replace entity {BOT} weapon.offhand with minecraft:shield")


def eats(lab) -> dict:
    reset(lab)
    lab.rc("difficulty easy", f"effect give {BOT} minecraft:hunger 60 250 true")
    lab.wait(lambda: lab.number(BOT, "foodLevel") <= 8, 60, "Hunger sinkt nicht")
    lab.rc(f"effect clear {BOT}")
    gear(lab)
    send(lab, "@gamer")
    time.sleep(3)  # der Auftrag laeuft, erst jetzt kommt das Essen
    lab.rc(f"item replace entity {BOT} inventory.4 with minecraft:cooked_porkchop 4")
    start = time.time()
    while time.time() - start < 30 and lab.number(BOT, "foodLevel") < 16:
        time.sleep(0.3)
    food, seconds = lab.number(BOT, "foodLevel"), round(time.time() - start, 1)
    left = amount(lab, BOT, "cooked_porkchop")
    reset(lab)
    return {"ok": food >= 16 and left < 4, "food": food, "left": left, "seconds": seconds}


def hunts(lab) -> dict:
    """Satt, aber ohne Vorrat: er muss die Schafe toeten koennen."""
    reset(lab)
    lab.rc("difficulty easy", f"effect give {BOT} minecraft:saturation 3 20 true")
    gear(lab)
    lab.rc(*(f"summon minecraft:sheep {x} {GROUND} 5" for x in (-3, 0, 3)))
    time.sleep(1)
    send(lab, "@gamer")
    start, sheep = time.time(), 3
    while time.time() - start < 60 and sheep == 3:
        time.sleep(0.5)
        found = re.search(r"count: (\d+)", lab.rc("execute if entity @e[type=sheep]")[0])
        sheep = int(found[1]) if found else 0
    seconds = round(time.time() - start, 1)
    reset(lab)
    return {"ok": sheep < 3, "sheep": sheep, "seconds": seconds}


SCENES = {"Isst mit Steinhacke im Rucksack": eats, "Toetet Schafe": hunts}
