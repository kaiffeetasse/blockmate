"""U11.1: Unter Wasser rechtzeitig auftauchen.

Run 31: der Bot ertrank fast im Wasser, weil die Schwimm-Hilfe nur greift, wenn Baritone gerade
keinen Weg rechnet (`isPathing()`). Mit einem laufenden Auftrag (hier: `goto` ans Land) steht er
am Beckenboden, die Luft laeuft ab (300 Ticks = 15 s) und er nimmt Erstickungsschaden.
Gemessen wird auf dem Server: Rückenposition ueber der Wasseroberflaeche, Luft wieder voll,
kein Schaden, kein Tod.
"""
from __future__ import annotations

import time

from stuck import order, state, stop

BOT = "LabBot"
GROUND = -60
DEPTH = 13
TOP = GROUND + DEPTH - 1  # Wasseroberflaeche (oberste Wasserschicht)


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -16 -61 -16 16 -61 16 minecraft:grass_block",
           "fill -16 -60 -16 16 -40 16 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}",
           f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def surface(lab) -> dict:
    reset(lab)
    lab.rc(f"fill -2 {GROUND} -2 2 {TOP + 3} 2 minecraft:glass",
           f"fill -1 {TOP} -1 1 {TOP + 3} 1 minecraft:air",
           f"fill -1 {GROUND} -1 1 {TOP - 1} 1 minecraft:water",
           f"tp {BOT} 0.5 {GROUND} 0.5 0 0",
           "gamerule naturalRegeneration false",
           f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(1)
    filled = all("passed" in r for r in lab.rc(f"execute if block 0 {GROUND} 0 minecraft:water",
                                               f"execute if block 0 {TOP - 1} 0 minecraft:water",
                                               f"execute if block 0 {TOP} 0 minecraft:air"))
    deaths, start, health, pos, top = lab.deaths(BOT), time.time(), lab.number(BOT, "Health"), [0.5, GROUND, 0.5], 0
    order(lab, f"goto 12 {GROUND} 0")
    while time.time() - start < 35:
        time.sleep(0.25)
        health = min(health, lab.number(BOT, "Health"))
        pos = state(lab).get("pos") or pos
        top = top + 1 if pos[1] > TOP - 2.0 else 0
        if lab.deaths(BOT) > deaths:
            break
    seconds = round(time.time() - start, 1)
    died = lab.deaths(BOT) > deaths
    surfaced = top >= 8  # 2 s an der Oberflaeche: Kopf in der Luft, Luft fuellt sich wieder
    lab.rc("gamerule naturalRegeneration true")
    stop(lab)
    reset(lab)
    return {"ok": filled and surfaced and not died and health >= 20.0,
            "filled": filled, "surfaced": surfaced, "died": died, "health": health,
            "pos": [round(v, 1) for v in pos], "seconds": seconds}


def tunnel(lab) -> dict:
    """U11.1: mit laufendem Weg unter Wasser (Baritone bleibt die ganze Zeit am Pathing)."""
    reset(lab)
    y = GROUND
    lab.rc("fill -3 -61 -3 23 -61 3 minecraft:grass_block",
           f"fill -3 -60 -3 23 {TOP + 3} 3 minecraft:glass",
           f"fill -2 {TOP} -2 22 {TOP + 3} 2 minecraft:air",
           f"fill -2 {y} -2 22 {TOP - 1} 2 minecraft:water",
           f"tp {BOT} 0.5 {y} 0.5 0 0",
           "gamerule naturalRegeneration false",
           f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(1)
    filled = all("passed" in r for r in lab.rc(f"execute if block 0 {y} 0 minecraft:water",
                                               f"execute if block 20 {y} 0 minecraft:water",
                                               f"execute if block 10 {TOP} 0 minecraft:air"))
    deaths, start, health, pos = lab.deaths(BOT), time.time(), lab.number(BOT, "Health"), [0.5, y, 0.5]
    order(lab, f"goto 20 {y} 0")
    while time.time() - start < 35:
        time.sleep(0.25)
        health = min(health, lab.number(BOT, "Health"))
        pos = state(lab).get("pos") or pos
        if lab.deaths(BOT) > deaths:
            break
    seconds = round(time.time() - start, 1)
    died = lab.deaths(BOT) > deaths
    lab.rc("gamerule naturalRegeneration true")
    stop(lab)
    reset(lab)
    return {"ok": filled and not died and health >= 20.0, "filled": filled, "died": died,
            "health": health, "pos": [round(v, 1) for v in pos], "seconds": seconds}


SCENES = {"Auftauchen": surface, "Unterwasser": tunnel}
