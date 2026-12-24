"""U4.3: Einen Block neben Lava abbauen und das Loch sofort wieder zumachen, ohne Schaden.

Run 28: beim Graben brach er eine Wand zu einer Lavaquelle und fiel hinein (20 -> 0 in 20 s, Ruestung
und Diamanthacke weg). Die Szene baut genau das nach: der Bot steht vor einem Steinblock, dahinter
liegt eine Lavaquelle, eingemauert in Stein. Auftrag ist, den Block abzubauen. Mit dem alten Koerper
laeuft die Lava in den Gang und verbrennt ihn; richtig ist: Loch auf, Block rein, kein Schaden.
"""
from __future__ import annotations

import time

from stuck import order, stop

BOT = "LabBot"
GROUND = -60


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -12 -61 -12 12 -61 12 minecraft:grass_block",
           "fill -12 -60 -12 12 -52 12 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def sealing(lab) -> dict:
    reset(lab)
    y = GROUND
    lab.rc(f"fill -3 {y - 1} -2 3 {y - 1} 5 minecraft:stone",
           f"fill -3 {y} 2 3 {y + 3} 5 minecraft:stone",
           f"setblock 0 {y} 1 minecraft:stone",
           f"setblock 0 {y} 2 minecraft:lava",
           f"tp {BOT} 0.5 {y} 0.5 0 0",
           f"give {BOT} minecraft:stone_pickaxe 1",
           f"give {BOT} minecraft:dirt 16",
           f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(1)
    built = all("passed" in r for r in lab.rc(f"execute if block 0 {y} 1 minecraft:stone",
                                              f"execute if block 0 {y} 2 minecraft:lava"))
    deaths, mark, start = lab.deaths(BOT), lab.mark(), time.time()
    order(lab, f"digarea 0 {y} 1 0 {y} 1")
    mined, health, seconds = False, lab.number(BOT, "Health"), 0.0
    while time.time() - start < 25:
        time.sleep(0.25)
        health = min(health, lab.number(BOT, "Health"))
        if "passed" in lab.rc(f"execute unless block 0 {y} 1 minecraft:stone")[0]:
            mined, seconds = True, round(time.time() - start, 1)
            break
        if lab.deaths(BOT) > deaths:
            break
    if mined:
        time.sleep(2)  # haelt der Block, oder laeuft die Lava nach?
        health = min(health, lab.number(BOT, "Health"))
    air = "passed" in lab.rc(f"execute if block 0 {y} 1 minecraft:air")[0]
    lava = "passed" in lab.rc(f"execute if block 0 {y} 1 minecraft:lava")[0]
    solid = "passed" in lab.rc(f"execute unless block 0 {y} 1 minecraft:air")[0] and not lava
    time.sleep(1)
    health = min(health, lab.number(BOT, "Health"))
    burned = [line for line in lab.lines(mark) if "by lava" in line or "onFire=true" in line]
    died = lab.deaths(BOT) > deaths
    sealed = mined and solid and not air and not lava
    stop(lab)
    reset(lab)
    return {"ok": built and mined and sealed and not died and not burned and health >= 20.0,
            "built": built, "mined": mined, "sealed": sealed, "died": died, "burned": len(burned),
            "health": health, "seconds": seconds or round(time.time() - start, 1)}


SEAL = {"Loch neben Lava": sealing}
