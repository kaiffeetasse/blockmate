"""E10.3: im Drachenatem sofort raus und draussen bleiben, solange die Wolke steht.

Der Drachenatem ist eine AreaEffectCloud (wie ein Verweiltrank). Die Szene nimmt dieselbe Entitaet
ohne Gifttrank: gemessen wird, ob der Bot den Atem verlaesst und nicht wieder hineinlaeuft.
"""
from __future__ import annotations

import math
import time

from portal import BOT, send, where

TIMEOUT = 40
SAFE = 10          # so weit weg schickt ihn GoalRunAway
RADIUS = 3.0       # Radius der Wolke
CLOUD_TICKS = 240  # 12 Sekunden
SAMPLE = 0.4


def prepare(lab) -> None:
    send(lab, "@idle")  # @stop wuerde die TaskRunner ganz aussschalten, dann reagiert keine Kette mehr
    lab.rc("difficulty peaceful", "kill @e[type=!player]", f"clear {BOT}",
           "fill -40 -61 -40 40 -61 40 minecraft:grass_block",
           "fill -40 -60 -40 40 -55 40 minecraft:air",
           f"tp {BOT} 0 -60 0 0 0", f"effect clear {BOT}",
           f"effect give {BOT} minecraft:instant_health 1 10 true")
    time.sleep(1.5)


def judge(samples: list[tuple[float, float]], died: bool) -> dict:
    """Grün: einmal SAFE weg und danach nie wieder in die Wolke, waehrend sie steht."""
    distances = [math.hypot(x, z) for x, z in samples]
    escaped = any(d >= SAFE for d in distances)
    back = False
    if escaped:
        first = next(i for i, d in enumerate(distances) if d >= SAFE)
        back = any(d < RADIUS for d in distances[first:])
    return {"ok": escaped and not back and not died, "escaped": escaped, "back": back, "died": died,
            "max": round(max(distances), 1) if distances else 0.0}


def in_breath(lab) -> dict:
    prepare(lab)
    lab.rc("difficulty easy")  # sonst ist die Abwehrkette aus und nichts passiert
    time.sleep(0.5)
    deaths = lab.deaths(BOT)
    lab.rc(f"summon minecraft:area_effect_cloud 0 -59 0 {{Duration:{CLOUD_TICKS}, Radius:{RADIUS}f}}")
    start, samples, died = time.time(), [], False
    while time.time() - start < CLOUD_TICKS / 20.0 and not died:
        time.sleep(SAMPLE)
        died = lab.deaths(BOT) > deaths
        _, pos = where(lab)
        samples.append((pos[0], pos[2]))
    lab.rc("kill @e[type=minecraft:area_effect_cloud]")
    return {**judge(samples, died), "seconds": round(time.time() - start, 1)}


SCENES = {"Atemwolke": in_breath}
