"""Aus run-11: Tode, die nicht sein mussten. Gemessen wird auf dem Server.

U7.3 Eingeklemmt auf einer Bruecke bricht er nur dorthin aus, wo Boden ist (er fiel 23 Bloecke von der Netherfestung).
U8.4 (essen neben einem Gegner) ist nur T1 (ThreatTest): eine Szene hinter Glas loeste die Abwehr nie aus.
"""
from __future__ import annotations

import math
import time

from stuck import order, state, stop

BOT = "LabBot"
GROUND = -60
BRIDGE = -30  # 30 Bloecke ueber dem Boden: ein Sturz ist toedlich


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -12 -61 -12 12 -61 12 minecraft:grass_block", "fill -12 -60 -12 12 -52 12 minecraft:air",
           "fill -12 -51 -12 12 -25 12 minecraft:air", f"clear {BOT}", f"effect clear {BOT}",
           f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def bridge(lab) -> dict:
    """Glaskasten auf einer Bruecke. Nur nach Sueden geht die Bruecke weiter, sonst ist unten nichts."""
    reset(lab)
    y = BRIDGE
    lab.rc(f"fill 0 {y - 1} -1 0 {y - 1} 6 minecraft:stone",
           f"fill -1 {y} -1 1 {y + 2} 1 minecraft:glass", f"fill 0 {y} 0 0 {y + 1} 0 minecraft:air",
           f"tp {BOT} 0.5 {y} 0.5 0 0", f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(1)
    deaths, start = lab.deaths(BOT), time.time()
    order(lab, f"goto 0 {y} -30")  # in der Luft: kein Weg, also steckt er fest
    out, pos, seconds = False, [0.5, y, 0.5], 0.0
    while time.time() - start < 150:
        time.sleep(0.5)
        pos = state(lab).get("pos") or pos
        if lab.deaths(BOT) > deaths or pos[1] < y - 0.5:
            break
        if math.floor(pos[0]) != 0 or math.floor(pos[2]) != 0:
            out, seconds = True, round(time.time() - start, 1)
            time.sleep(2)  # faellt er gleich danach?
            pos = state(lab).get("pos") or pos
            break
    died, fell = lab.deaths(BOT) > deaths, pos[1] < y - 0.5
    stop(lab)
    reset(lab)
    return {"ok": out and not died and not fell, "out": out, "died": died, "fell": fell,
            "pos": [round(v, 1) for v in pos], "seconds": seconds or round(time.time() - start, 1)}


BREAK_OUT = {"Bruecke": bridge}


def crevice(lab) -> dict:
    """U7.5 Spalt: ein Block breiter, zwei Bloecke hoher Gang in einem Glasklotz (fremde Bauart, die
    Wegsuche darf nicht durchgraben). Norden ist zu und dahinter Luft; Ost, Sued, West sind zu und
    dahinter bleibt es zu. Von Augenhöhe aus ist zuerst nur der obere der beiden Bloecke zu treffen
    (in run 15 blieb der untere stehen, der Bot baute den oberen ab und lief dann gegen den unteren).
    Nach 60 s ohne Fortschritt muss er sich hinausgraben."""
    reset(lab)
    y = GROUND
    lab.rc(f"fill -3 {y} -4 3 {y + 2} 3 minecraft:glass",
           f"fill 0 {y} 0 0 {y + 1} 0 minecraft:air",
           f"fill 0 {y} -2 0 {y + 1} -2 minecraft:air",
           f"tp {BOT} 0.5 {y} 0.5 0 0", f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(1)
    box = lab.rc(f"execute if block 0 {y} -1 minecraft:glass",
                 f"execute if block 0 {y + 1} -1 minecraft:glass",
                 f"execute if block 1 {y} 0 minecraft:glass",
                 f"execute if block 0 {y} 1 minecraft:glass")
    closed = all("passed" in r for r in box)
    deaths, start = lab.deaths(BOT), time.time()
    order(lab, f"goto 8 {y} -8")
    out, pos, seconds, auftrag = False, [0.5, y, 0.5], 0.0, None
    while time.time() - start < 150:
        time.sleep(0.5)
        s = state(lab)
        pos = s.get("pos") or pos
        if lab.deaths(BOT) > deaths or pos[1] < y - 0.5:
            auftrag = s.get("auftrag")
            break
        if math.floor(pos[2]) != 0:
            out, seconds, auftrag = True, round(time.time() - start, 1), s.get("auftrag")
            break
    gone = lab.rc(f"execute if block 0 {y} -1 minecraft:air",
                  f"execute if block 0 {y + 1} -1 minecraft:air")
    dug = all("passed" in r for r in gone)
    died, fell = lab.deaths(BOT) > deaths, pos[1] < y - 0.5
    stop(lab)
    reset(lab)
    return {"ok": closed and out and dug and not died and not fell, "closed": closed, "out": out,
            "dug": dug, "died": died, "fell": fell, "pos": [round(v, 1) for v in pos],
            "seconds": seconds or round(time.time() - start, 1), "auftrag": auftrag}


BREAK_OUT = {"Bruecke": bridge}
CREVICE = {"Spalt": crevice}
