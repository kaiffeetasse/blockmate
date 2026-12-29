"""U11.3: 30 Bloecke tief fallen und sich mit dem Wassereimer fangen.

Ohne Wasser kostet der Fall 27 Leben (Tiefe minus 3), er ist also toedlich. Gemessen wird auf dem
Server: der Bot war wirklich oben, kommt unten an, lebt und hat keinen Schaden genommen.
Gegenprobe 2026-12-29: dieselben Szenen ohne Eimer enden beide toedlich.
"""
from __future__ import annotations

import time

from stuck import order, stop

BOT = "LabBot"
GROUND = -60
DEPTH = 30


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -12 -61 -12 12 -61 12 minecraft:grass_block", "fill -12 -60 -12 12 -52 12 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def height(lab) -> float:
    return lab.number(BOT, "Pos[1]")


def fall(lab, x: float) -> dict:
    reset(lab)
    lab.rc("gamerule naturalRegeneration false", f"effect give {BOT} minecraft:instant_health 1 4 true",
           f"give {BOT} minecraft:water_bucket 1", f"give {BOT} minecraft:cooked_beef 16")
    order(lab, f"goto 10 {GROUND} 0")
    lab.rc(f"tp {BOT} {x} {GROUND + DEPTH} 0.5 0 0")
    deaths, start = lab.deaths(BOT), time.time()
    top = y = height(lab)
    health = lab.number(BOT, "Health")
    while time.time() - start < 10 and lab.deaths(BOT) == deaths:
        y = height(lab)
        health = min(health, lab.number(BOT, "Health"))
        if y < GROUND + 1:
            break
        time.sleep(0.1)
    time.sleep(1)  # der Fallschaden kommt erst mit dem Aufprall
    died = lab.deaths(BOT) > deaths
    health = min(health, lab.number(BOT, "Health"))
    lab.rc("gamerule naturalRegeneration true")
    reset(lab)
    return {"ok": top > GROUND + DEPTH / 2 and y < GROUND + 1 and not died and health >= 20,
            "top": round(top, 1), "y": round(y, 1), "died": died, "health": health}


SCENES = {"Mitte": lambda lab: fall(lab, 0.5), "Kante": lambda lab: fall(lab, 0.95)}
