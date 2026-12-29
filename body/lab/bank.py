"""U11.4: Aus tiefem Wasser mit steilem Ufer herauskommen.

Baritone graebt sich selbst hinaus, diese Szene passt darauf auf. Rot war sie 2 von 18 Mal; beim zweiten
Mal hing der Server 6 s, und der Auftrag endete zu frueh (U7.10).
Becken 5x5 in einem Erdsockel: Wasser 5 tief (-60..-56, Oberflaeche y=-55), Rand (Stehhoehe) y=-52,
also 3 Bloecke ueber dem Wasser. Gemessen wird auf dem Server: er steht ausserhalb des Beckens auf
Randhoehe, lebt, hat keinen Schaden.
Zeitlimit 120 s: ein Block Erde mit blosser Hand kostet schwimmend 3,75 s (5-fach, nicht am Boden),
eine Treppe aus rund 10 Bloecken also unter 40 s; 120 s laesst dazu die 60-s-Stuck-Kette einmal zu.
"""
from __future__ import annotations

import time

from stuck import order, stop

BOT = "LabBot"
GROUND = -60
SURFACE = GROUND + 4   # oberste Wasserschicht (-56)
RIM = SURFACE + 4      # Stehhoehe auf dem Rand (-52)
LIMIT = 120


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -16 -61 -16 16 -61 16 minecraft:grass_block",
           "fill -16 -60 -16 16 -40 16 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def is_(lab, condition: str) -> bool:
    return "passed" in lab.rc(f"execute {condition}")[0]


def climb(lab, items: list[str]) -> dict:
    reset(lab)
    lab.rc(f"fill -8 {GROUND} -8 12 {RIM - 2} 8 minecraft:dirt",
           f"fill -8 {RIM - 1} -8 12 {RIM - 1} 8 minecraft:grass_block",
           f"fill -2 {GROUND} -2 2 {RIM - 1} 2 minecraft:air",
           f"fill -2 {GROUND} -2 2 {SURFACE} 2 minecraft:water",
           f"tp {BOT} 0.5 {SURFACE} 0.5 0 0",
           "gamerule naturalRegeneration false",
           f"effect give {BOT} minecraft:instant_health 1 4 true",
           *(f"give {BOT} {item}" for item in items))
    time.sleep(0.5)
    filled = all(is_(lab, f"if block {x} {y} {z} minecraft:water")
                 for x, z in ((-2, -2), (2, 2), (0, 0)) for y in (GROUND, SURFACE))
    wet = is_(lab, f"at {BOT} if block ~ ~ ~ minecraft:water")
    deaths, start, health = lab.deaths(BOT), time.time(), lab.number(BOT, "Health")
    order(lab, f"goto 9 {RIM} 0")
    out, pos = False, [0.5, SURFACE, 0.5]
    while time.time() - start < LIMIT and lab.deaths(BOT) == deaths:
        time.sleep(0.5)
        health = min(health, lab.number(BOT, "Health"))
        pos = [lab.number(BOT, f"Pos[{i}]") for i in range(3)]
        outside = not (-2 <= pos[0] < 3 and -2 <= pos[2] < 3)
        if outside and pos[1] >= RIM - 0.01 and lab.number(BOT, "OnGround") == 1:
            out = True
            break
    seconds = round(time.time() - start, 1)
    died = lab.deaths(BOT) > deaths
    lab.rc("gamerule naturalRegeneration true")
    reset(lab)
    return {"ok": filled and wet and out and not died and health >= 20, "filled": filled, "wet": wet,
            "out": out, "died": died, "health": health, "pos": [round(v, 1) for v in pos], "seconds": seconds}


SCENES = {
    "Werkzeug": lambda lab: climb(lab, ["minecraft:stone_pickaxe 1", "minecraft:stone_shovel 1",
                                        "minecraft:cobblestone 16", "minecraft:dirt 16",
                                        "minecraft:cooked_beef 16"]),
    "Leere Haende": lambda lab: climb(lab, ["minecraft:cooked_beef 16"]),
}
