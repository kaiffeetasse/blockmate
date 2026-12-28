"""U11.2: Brennen - rechtzeitig ins Wasser oder mit dem Wassereimer loeschen.

Run 19/31: der Bot lief brennend weiter. Gemessen wird auf dem Server: der Feuertick-Zaehler
(`Fire` am Spieler) muss schnell auf 0 gehen, bevor er ausbrennt. Brennen dauert ohne Wasser
15 s (300 Ticks) und kostet dabei rund 14 Leben - wer in wenigen Sekunden aus ist, hat Wasser
benutzt oder erreicht.
"""
from __future__ import annotations

import time

from stuck import order, state, stop

BOT = "LabBot"
GROUND = -60


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -12 -61 -12 12 -61 12 minecraft:grass_block", "fill -12 -60 -12 12 -52 12 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def fire_ticks(lab) -> float:
    return lab.number(BOT, "Fire")


def ignite(lab) -> bool:
    """Bot einen Moment in Lava stellen, die Lava wieder wegnehmen. Ein Feuerblock brennt nicht
    (nur Kontaktschaden, Feuer-Ticks bleiben 0); Lava setzt in Brand. Resistenz nimmt den
    Lavaschaden heraus, damit der Test wirklich das Brennen misst."""
    lab.rc(f"effect give {BOT} minecraft:resistance 5 4 true", f"setblock 0 {GROUND} 0 minecraft:lava")
    time.sleep(0.2)
    lab.rc(f"setblock 0 {GROUND} 0 minecraft:air", f"effect clear {BOT} minecraft:resistance")
    time.sleep(0.2)
    return fire_ticks(lab) > 0


def run(lab, prepare, after) -> dict:
    reset(lab)
    y = GROUND
    lab.rc(f"fill -2 {y - 1} -2 11 {y - 1} 2 minecraft:stone",
           "gamerule naturalRegeneration false",
           f"give {BOT} minecraft:cooked_beef 16",
           f"tp {BOT} 0.5 {y} 0.5 0 0")
    prepare(lab)
    time.sleep(1)
    order(lab, f"goto 10 {y} 0")
    burning = ignite(lab)
    after(lab)
    deaths, start = lab.deaths(BOT), time.time()
    health, seconds, pos = lab.number(BOT, "Health"), 0.0, [0.5, y, 0.5]
    ticks = fire_ticks(lab) if burning else 0
    while burning and time.time() - start < 20:
        time.sleep(0.25)
        health = min(health, lab.number(BOT, "Health"))
        pos = state(lab).get("pos") or pos
        ticks = fire_ticks(lab)
        if ticks <= 0:
            seconds = round(time.time() - start, 1)
            break
        if lab.deaths(BOT) > deaths:
            break
    time.sleep(1)
    health = min(health, lab.number(BOT, "Health"))
    died = lab.deaths(BOT) > deaths
    lab.rc("gamerule naturalRegeneration true")
    stop(lab)
    reset(lab)
    return {"burning": burning, "out": ticks <= 0, "seconds": seconds, "died": died,
            "health": health, "pos": [round(v, 1) for v in pos]}


def bucket(lab) -> dict:
    """Mit Wassereimer: auf die Fuesse giessen statt zu rennen. Der Eimer kommt erst nach dem
    Anzuenden, sonst loescht der Koerper (U4.4) die Lava, bevor sie brennt."""
    result = run(lab, lambda l: None, lambda l: l.rc(f"give {BOT} minecraft:water_bucket 1"))
    result["ok"] = (result["burning"] and result["out"] and not result["died"]
                    and result["seconds"] <= 5 and result["health"] >= 16.0)
    return result


def pool(lab) -> dict:
    """Ohne Eimer: das Wasser liegt 4 Bloecke entfernt, er muss hineinlaufen."""
    def make(l) -> None:
        l.rc(f"fill 4 {GROUND - 1} -1 6 {GROUND - 1} 1 minecraft:water")

    result = run(lab, make, lambda l: None)
    pos = result["pos"]
    result["wet"] = 4 <= int(pos[0] // 1) <= 7 and -2 <= int(pos[2] // 1) <= 2
    result["ok"] = (result["burning"] and result["out"] and not result["died"]
                    and result["seconds"] <= 10 and result["health"] >= 16.0 and result["wet"])
    return result


SCENES = {"Eimer": bucket, "Wasser": pool}
