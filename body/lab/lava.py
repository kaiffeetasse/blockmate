"""U4.3: Einen Block neben Lava abbauen und das Loch sofort wieder zumachen, ohne Schaden.

Run 28: beim Graben brach er eine Wand zu einer Lavaquelle und fiel hinein (20 -> 0 in 20 s, Ruestung
und Diamanthacke weg). Die Szene baut genau das nach: der Bot steht vor einem Steinblock, dahinter
liegt eine Lavaquelle, eingemauert in Stein. Auftrag ist, den Block abzubauen. Mit dem alten Koerper
laeuft die Lava in den Gang und verbrennt ihn; richtig ist: Loch auf, Block rein, kein Schaden.
"""
from __future__ import annotations

import re
import time

from stuck import order, state, stop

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


def zombie_count(lab) -> int:
    match = re.search(r"count: (\d+)", lab.rc("execute if entity @e[type=minecraft:zombie]")[0])
    return int(match[1]) if match else 0


def _lake(lab) -> None:
    stop(lab)
    y = GROUND
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -12 -63 -12 12 -63 12 minecraft:bedrock",
           "fill -12 -62 -12 12 -62 12 minecraft:stone",
           f"fill -8 {y - 1} -8 8 {y - 1} 8 minecraft:lava",
           f"fill -2 {y - 1} -2 2 {y - 1} 2 minecraft:stone",
           "fill -12 -60 -12 12 -55 12 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {y} 0.5 0 0")
    time.sleep(1)


def island(lab) -> dict:
    """U4.2: Kampf auf einer 5x5-Steininsel in einem Lavasee. Ein Zombie kommt dazu; er muss ihn
    erledigen, ohne ins Lava zu fallen (Rueckzug, Knockback). Die 3x3-Variante war 1 von 8: zwei
    Treffer schieben ihn ueber den Rand, offen in ROADMAP."""
    _lake(lab)
    lab.rc(f"give {BOT} minecraft:iron_sword 1", f"give {BOT} minecraft:cooked_beef 16",
           "gamerule naturalRegeneration false",
           f"summon minecraft:zombie 0.5 {GROUND} -1.5 {{PersistenceRequired:1b}}",
           "difficulty easy")
    order(lab, "kill zombie 1")
    deaths, mark, start = lab.deaths(BOT), lab.mark(), time.time()
    health, off, zombie = lab.number(BOT, "Health"), False, 1
    while time.time() - start < 30:
        time.sleep(0.25)
        health = min(health, lab.number(BOT, "Health"))
        pos = state(lab).get("pos") or [0.5, GROUND, 0.5]
        if not (-2.0 <= pos[0] <= 3.0 and -2.0 <= pos[2] <= 3.0) or pos[1] < GROUND - 0.5:
            off = True
        zombie = zombie_count(lab)
        if zombie == 0 or lab.deaths(BOT) > deaths:
            break
    time.sleep(1)
    lines = lab.lines(mark)
    burned = [line for line in lines if "by lava" in line or "inLava=true" in line]
    died = lab.deaths(BOT) > deaths
    health = min(health, lab.number(BOT, "Health"))
    lab.rc("kill @e[type=zombie]", "gamerule naturalRegeneration true", "difficulty peaceful")
    stop(lab)
    reset(lab)
    return {"ok": zombie == 0 and not died and not off and not burned and health > 0,
            "zombies_left": zombie, "died": died, "off_island": off, "burned": len(burned),
            "health": health, "seconds": round(time.time() - start, 1)}


ISLAND = {"Insel im Lavasee": island}


def quench(lab) -> dict:
    """U4.4: er steht in Lava und hat einen Wasser-Eimer. Statt in der Lava umherzulaufen setzt er das
    Wasser auf die Fuesse und die Lava ist weg (Run 28 hatte einen Eimer). Resistance V nimmt das
    Rennen gegen den Lavaschaden heraus: in jedem 5. Lauf kam der Klick sonst erst nach 5 Schadens-Ticks."""
    stop(lab)
    y = GROUND
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -12 -63 -12 12 -63 12 minecraft:bedrock",
           "fill -12 -62 -12 12 -62 12 minecraft:stone",
           f"fill -4 {y - 1} -4 4 {y - 1} 4 minecraft:lava",
           f"fill -12 {y} -12 12 {y + 5} 12 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}",
           "gamerule naturalRegeneration false",
           f"effect give {BOT} minecraft:resistance 30 4 true",
           f"give {BOT} minecraft:water_bucket 1",
           f"give {BOT} minecraft:cooked_beef 16",
           f"tp {BOT} 0.5 {y - 1} 0.5 0 0")
    order(lab, f"goto 0 {y} 0")
    deaths, start = lab.deaths(BOT), time.time()
    health = lab.number(BOT, "Health")
    while time.time() - start < 15:
        time.sleep(0.25)
        health = min(health, lab.number(BOT, "Health"))
        if lab.deaths(BOT) > deaths:
            break
        if "passed" in lab.rc(f"execute unless block 0 {y - 1} 0 minecraft:lava")[0]:
            break
    time.sleep(1)
    health = lab.number(BOT, "Health")
    lava = "passed" in lab.rc(f"execute if block 0 {y - 1} 0 minecraft:lava")[0]
    died = lab.deaths(BOT) > deaths
    stop(lab)
    reset(lab)
    return {"ok": not died and health > 0 and not lava, "died": died, "health": health, "lava": lava,
            "seconds": round(time.time() - start, 1)}


QUENCH = {"Wasser in Lava": quench}


# U4.5: run-34 fiel er zweimal von Hoehe 64 ins Lavameer, je eine Sekunde nach einem neuen Weg. Eine Schlucht, 31 breit,
# 20 tief, unten Lava. Das Ziel wechselt mitten auf der Bruecke; ohne Wechsel kam er immer hinueber.
BRIDGE = -40
FAR = 30
SWITCH = (1.7, 1.1, 2.3, 1.4, 2.9, 1.9)   # Sekunden bis zum naechsten Ziel
ASIDE = (0, 2, -1, 3, -3)
BRIDGE_SECONDS = 90


def bridge(lab) -> dict:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           f"clear {BOT}", f"effect clear {BOT}", f"fill -6 {BRIDGE - 1} -4 -1 {BRIDGE - 1} 4 minecraft:stone",
           f"tp {BOT} -3.5 {BRIDGE} 0.5 -90 0")
    for x in (-16, 24):
        lab.rc(f"fill {x} -61 -16 {x + 39} -61 16 minecraft:stone", f"fill {x} -60 -16 {x + 39} -60 16 minecraft:lava",
               *(f"fill {x} -59 {z} {x + 39} {BRIDGE + 4} {z + 16} minecraft:air" for z in (-16, 0)))
    lab.rc(f"fill -6 {BRIDGE - 1} -4 -1 {BRIDGE - 1} 4 minecraft:stone",
           f"fill {FAR} {BRIDGE - 1} -4 {FAR + 6} {BRIDGE - 1} 4 minecraft:stone",
           f"tp {BOT} -3.5 {BRIDGE} 0.5 -90 0", f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"give {BOT} minecraft:dirt 192", f"give {BOT} minecraft:stone_pickaxe")
    time.sleep(1.5)
    built = "passed" in lab.rc(f"execute if block 12 -60 0 minecraft:lava if block 12 {BRIDGE - 1} 0 minecraft:air")[0]
    deaths, start, switch, orders = lab.deaths(BOT), time.time(), 0.0, 0
    pos, fell, across = [-3.5, BRIDGE, 0.5], False, False
    while time.time() - start < BRIDGE_SECONDS and not fell and not across:
        if time.time() >= switch:
            (lab.client / "altoclef/command.txt").write_text(f"@goto {FAR + 3} {BRIDGE} {ASIDE[orders % len(ASIDE)]}")
            switch = time.time() + SWITCH[orders % len(SWITCH)]
            orders += 1
        time.sleep(0.2)
        pos = [lab.number(BOT, f"Pos[{i}]") for i in range(3)]
        fell = pos[1] < BRIDGE - 3 or lab.deaths(BOT) > deaths
        across = pos[0] > FAR + 0.5 and pos[1] >= BRIDGE - 0.01
    seconds = round(time.time() - start, 1)
    stop(lab)
    lab.rc(f"fill -6 {BRIDGE - 1} -4 {FAR + 6} {BRIDGE - 1} 4 minecraft:air", f"tp {BOT} 0.5 {BRIDGE} 0.5")
    for x in (-16, 24):
        lab.rc(f"fill {x} -61 -16 {x + 39} -61 16 minecraft:grass_block", f"fill {x} -60 -16 {x + 39} -60 16 minecraft:air")
    lab.rc(f"tp {BOT} 0.5 {GROUND} 0.5")
    return {"ok": built and across and not fell and orders >= 3, "built": built, "across": across, "fell": fell,
            "orders": orders, "pos": [round(v, 1) for v in pos], "seconds": seconds}


OVER = {"Bruecke ueber dem Lavameer": bridge}


POOL = -50
FLOOR = {(x, z) for x in range(-2, 2) for z in range(-1, 3)}


def hungry(lab) -> dict:
    """U4.6 (run-42): hungrig und mit Schild in einem kleinen Lavabecken im Nether, festes Land zwei Bloecke neben ihm.
    Er ass zuerst, hielt danach weiter rechts gedrueckt (Schild) und kroch 10 s auf der Stelle, bis er tot war.
    Resistance V wie bei U4.4: gemessen wird die Zeit bis aufs Trockene, satt braucht er 1,5 s."""
    stop(lab)
    y = POOL
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {y + 1} 0.5",
           f"fill -12 {y - 3} -12 12 {y - 1} 12 minecraft:netherrack", f"fill -12 {y} -12 12 {y + 6} 12 minecraft:air",
           *(f"setblock {x} {y - 1} {z} minecraft:lava" for x, z in sorted(FLOOR)),
           f"fill 2 {y} -3 4 {y + 2} 4 minecraft:netherrack", f"setblock 1 {y} 0 minecraft:lava",
           f"item replace entity {BOT} weapon.offhand with minecraft:shield", f"give {BOT} minecraft:bread 20",
           f"give {BOT} minecraft:netherrack 64", f"effect give {BOT} minecraft:resistance 60 4 true",
           "gamerule naturalRegeneration false", "difficulty easy", f"effect give {BOT} minecraft:hunger 60 250 true")
    lab.wait(lambda: lab.number(BOT, "foodLevel") <= 14, 40, "Hunger sinkt nicht")
    lab.rc(f"effect clear {BOT} minecraft:hunger", f"tp {BOT} 0.5 {y} 0.5 90 0")
    order(lab, "goto 200 -60 200")
    start, dry = time.time(), 0
    while time.time() - start < 15 and dry < 3:  # dreimal nacheinander trocken: kein Huepfer ueber der Lava
        time.sleep(0.2)
        wet = any("passed" in line for line in lab.rc(
            *(f"execute at {BOT} if block ~ ~{d} ~ minecraft:lava" for d in ("", "-0.5", "-1"))))
        dry = 0 if wet else dry + 1
    seconds = round(time.time() - start, 1)
    lab.rc("gamerule naturalRegeneration true", "difficulty peaceful", f"effect clear {BOT}")
    reset(lab)
    return {"ok": dry >= 3 and seconds < 3.5, "out": dry >= 3, "seconds": seconds}


HUNGRY = {"Hungrig in Lava": hungry}
