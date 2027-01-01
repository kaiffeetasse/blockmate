"""E8.6: das Ziel liegt tief unter dem Meeresgrund (run-45).

Die Festung lag unter 28 Bloecken Wasser. Die Wegsuche schwimmt nur an der Oberflaeche: 42 Minuten lang fand er von oben
keinen Weg hinunter, mit allen zwoelf Enderaugen im Rucksack. Hier ein Becken mit Waenden, die er nicht umgehen kann.
"""
from __future__ import annotations

import math
import time

from stuck import order, state, stop

BOT = "LabBot"
WIDE = 12
BED, TOP = -28, 0          # Meeresgrund (Kies) und oberste Wasserschicht, wie in run-45 28 Bloecke Wasser
ROOM = (4, -50, 4)
KIT = ("diamond_pickaxe", "stone_shovel", "cobblestone 64", "cooked_beef 16")
SECONDS = 120


def reset(lab) -> None:
    stop(lab)
    w = WIDE + 1
    lab.rc("difficulty peaceful", "gamerule doMobSpawning false", "time set day", "gamerule doDaylightCycle false",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 40.5 -59 0.5",
           *(f"fill -{w} {y} -{w} {w} {min(y + 30, TOP + 4)} {w} minecraft:air" for y in range(-60, TOP + 5, 31)),
           "kill @e[type=!player]")
    time.sleep(1)


def dive(lab, bed: str = "gravel", hungry: bool = False) -> dict:
    reset(lab)
    w, (x, y, z) = WIDE + 1, ROOM
    lab.rc(f"fill -{w} -60 -{w} {w} -30 {w} minecraft:barrier", f"fill -{w} -29 -{w} {w} {TOP + 4} {w} minecraft:barrier",
           f"fill -{WIDE} -60 -{WIDE} {WIDE} {BED - 1} {WIDE} minecraft:stone",
           f"fill -{WIDE} {BED} -{WIDE} {WIDE} {BED} {WIDE} minecraft:{bed}",
           f"fill -{WIDE} {BED + 1} -{WIDE} {WIDE} {TOP} {WIDE} minecraft:water",
           f"fill -{WIDE} {TOP + 1} -{WIDE} {WIDE} {TOP + 4} {WIDE} minecraft:air",
           f"fill {x - 1} {y} {z - 1} {x + 1} {y + 2} {z + 1} minecraft:air",
           f"tp {BOT} 0.5 {TOP} 0.5 0 0", "difficulty easy", *(f"give {BOT} minecraft:{item}" for item in KIT))
    time.sleep(1)
    deaths, start, health, pos, bites = lab.deaths(BOT), time.time(), 20.0, [0.5, TOP, 0.5], 0
    order(lab, f"goto {x} {y} {z}")
    there = False
    while time.time() - start < SECONDS and not there and lab.deaths(BOT) == deaths:
        time.sleep(0.5)
        health = min(health, lab.number(BOT, "Health"))
        pos = state(lab).get("pos") or pos
        if hungry and pos[1] < TOP - 6:  # Werte aus run-45, auf dem Weg nach unten wird er hungrig
            lab.rc(f"effect give {BOT} minecraft:hunger 3 250 true", f"damage {BOT} 4.4 minecraft:generic")
            hungry = False
        bites += BED < pos[1] < TOP - 6 and "cooked_beef" in lab.rc(f"data get entity {BOT} SelectedItem.id")[0]
        there = math.dist(pos, (x + 0.5, y, z + 0.5)) < 1.5
    seconds, died = round(time.time() - start, 1), lab.deaths(BOT) > deaths
    dry = "passed" in lab.rc(f"execute if block {x} {y} {z} minecraft:air")[0]
    reset(lab)
    lab.rc("gamerule doMobSpawning true")
    return {"ok": there and dry and not died and health >= 10 and not bites, "there": there, "dry": dry, "died": died, "health": round(health, 1),
            "bites": bites, "pos": [round(v, 1) for v in pos], "seconds": seconds}


def ice(lab) -> dict:
    """Eisberg-Meer: unter ihm erst Eis, dann wieder Wasser. Gebrochenes Eis wird selbst zu Wasser."""
    return dive(lab, "packed_ice")


def hungry(lab) -> dict:
    """Spielstand von run-45 nachgespielt: am Grund ass er 10 s lang, die Luft ging aus, er kam mit 2,9 Leben hoch."""
    return dive(lab, hungry=True)


def stubborn(lab) -> dict:
    """Der Grund geht nicht auf, so wie in zwei Nachspielen von run-45: umkehren, bevor es knapp wird."""
    reset(lab)
    w = WIDE + 1
    lab.rc(f"fill -{w} {BED} -{w} {w} {TOP + 4} {w} minecraft:barrier",
           f"fill -{WIDE} {BED + 1} -{WIDE} {WIDE} {TOP} {WIDE} minecraft:water",
           f"fill -{WIDE} {TOP + 1} -{WIDE} {WIDE} {TOP + 4} {WIDE} minecraft:air",
           f"tp {BOT} 0.5 {TOP} 0.5 0 0", "difficulty easy", *(f"give {BOT} minecraft:{item}" for item in KIT),
           f"damage {BOT} 4.4 minecraft:generic")
    deaths, start, health, low, up = lab.deaths(BOT), time.time(), 20.0, 0.0, False
    order(lab, f"goto {ROOM[0]} {ROOM[1]} {ROOM[2]}")
    while time.time() - start < 60 and not up and lab.deaths(BOT) == deaths:
        time.sleep(0.5)
        health = min(health, lab.number(BOT, "Health"))
        y = (state(lab).get("pos") or [0, TOP, 0])[1]
        low = min(low, y)
        up = low < BED + 3 and y > TOP - 1
    seconds, died = round(time.time() - start, 1), lab.deaths(BOT) > deaths
    reset(lab)
    lab.rc("gamerule doMobSpawning true")
    return {"ok": up and not died and health >= 5, "up": up, "died": died, "health": round(health, 1), "low": round(low, 1),
            "seconds": seconds}


SEA = {"Ziel unter dem Meeresgrund": dive, "Eis am Meeresgrund": ice, "Hungrig unter dem Meer": hungry,
       "Grund geht nicht auf": stubborn}
