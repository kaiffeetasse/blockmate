"""U13.2: fuenf Minuten zwischen Endermen arbeiten, ohne dass einer angreift.

Run 2: 23 Endermentreffer im End. Sechs echte Endermen (mit KI, in Zaun-Pferchen, nachts) stehen an den Enden
seines Laufwegs und hinter den zwei Mauern, die er abbaut. Gemessen wird auf dem Server: AngerTime, Schaden,
dass alle sechs die ganze Zeit in der Naehe waren und dass wirklich gearbeitet wurde.

Gehen aendert den Pitch nicht, und nach dem Abbauen schaut er auf den Boden. Vor jedem Weg hebt die Szene den
Blick deshalb waagrecht (wie nach einem Blick auf etwas in Augenhoehe), sonst wird nichts geprueft.
"""
from __future__ import annotations

import math
import re
import time

from stuck import order, state, stop

BOT = "LabBot"
GROUND = -60
SECONDS = 300
PENS = ((-20, 0), (32, 0), (-20, 4), (32, -4), (5, 8), (5, -8))
WALLS = (4, -4)  # z der Mauern, x 4..7, drei hoch


def wall(lab, z: int) -> None:
    lab.rc(f"fill 4 {GROUND} {z} 7 {GROUND + 2} {z} minecraft:stone")


def prepare(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set 18000", "weather clear",
           "gamerule doDaylightCycle false", "gamerule mobGriefing false",
           f"fill -24 {GROUND - 1} -12 36 {GROUND - 1} 12 minecraft:grass_block",
           f"fill -24 {GROUND} -12 36 {GROUND + 8} 12 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0",
           f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"give {BOT} minecraft:diamond_pickaxe", f"give {BOT} minecraft:cooked_beef 16")
    for z in WALLS:
        wall(lab, z)
    for x, z in PENS:
        lab.rc(f"fill {x - 1} {GROUND} {z - 1} {x + 1} {GROUND} {z + 1} minecraft:oak_fence outline",
               f"setblock {x} {GROUND} {z} minecraft:air")
    time.sleep(1)
    lab.rc("difficulty easy", *(f"summon minecraft:enderman {x + 0.5} {GROUND} {z + 0.5} "
                                "{PersistenceRequired:1b}" for x, z in PENS))


def count(lab, selector: str, at: str = "") -> int:
    answer = lab.rc(f"execute {at}if entity {selector}")[0]
    match = re.search(r"count: (\d+)", answer)
    return int(match[1]) if match else 0


def hurt(lab) -> int:
    lab.rc("scoreboard objectives add labHurt minecraft.custom:minecraft.damage_taken")
    match = re.search(r"has (\d+)", lab.rc(f"scoreboard players get {BOT} labHurt")[0])
    return int(match[1]) if match else 0


def work(lab) -> dict:
    prepare(lab)
    calm = count(lab, "@e[type=minecraft:enderman,nbt={AngerTime:0}]")
    deaths, damage = lab.deaths(BOT), hurt(lab)
    jobs = [("goto", 12), ("dig", WALLS[0]), ("goto", 0), ("dig", WALLS[1])]
    near, angry, dug, walked, step, last = len(PENS), False, 0, 0.0, 0, state(lab).get("pos")
    start = time.time()
    while not angry and time.time() - start < SECONDS:
        kind, value = jobs[step % len(jobs)]
        if kind == "goto":
            lab.rc(f"execute as {BOT} at @s run tp @s ~ ~ ~ ~ 0")
        order(lab, f"goto {value} {GROUND} 0" if kind == "goto"
              else f"digarea 4 {GROUND} {value} 7 {GROUND + 2} {value}")
        began, done = time.time(), False
        while not done and not angry and time.time() - began < 60 and time.time() - start < SECONDS:
            time.sleep(0.5)
            # AngerTime, nicht der Treffer: die Runde endet beim ersten wuetenden Enderman.
            angry = count(lab, "@e[type=minecraft:enderman,nbt=!{AngerTime:0}]") > 0
            near = min(near, count(lab, "@e[type=minecraft:enderman,distance=..45]", f"at {BOT} "))
            pos = state(lab).get("pos") or last
            if last and pos:
                walked += math.dist(pos, last)
            last = pos
            if kind == "goto":
                done = bool(pos) and abs(pos[0] - value - 0.5) < 1.5
            else:
                done = "passed" in lab.rc(f"execute if blocks 4 {GROUND} {value} 7 {GROUND + 2} {value} "
                                          f"4 {GROUND + 6} {value} all")[0]
        if kind == "dig" and done:
            dug += 12
            stop(lab)
            wall(lab, value)
        step += 1
        time.sleep(1.1)  # die Auftragsnummer ist die Sekunde
    seconds = round(time.time() - start, 1)
    died = lab.deaths(BOT) > deaths
    damage = hurt(lab) - damage
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "gamerule mobGriefing true")
    ok = (calm == len(PENS) and not angry and not died and damage == 0 and near == len(PENS)
          and seconds >= SECONDS and dug >= 48 and walked >= 100)
    return {"ok": ok, "angry": angry, "seconds": seconds, "calm_start": calm, "near_min": near, "dug": dug,
            "walked": round(walked), "orders": step, "damage": damage, "died": died}


SCENES = {"Zwischen Endermen": work}


# U13.3: ein Enderman ist trotzdem wuetend. Er bekaempft ihn unter einem 2 hohen Dach und laeuft dann weiter.
# Ein Treffer ist 7 Schaden (normal); mehr als einer ist zu viel, der offene Kampf kostet ein Vielfaches.
ROOF_DAMAGE = 70       # damage_taken zaehlt in Zehnteln
ROOF_GOAL = 24
ROOF_TIMEOUT = 60
STANDING = (-4, 4)     # x, z des vorhandenen Dachs
# Steht er schon neben ihm (x, z; der Bot steht bei 0.5, 0.5), schlaegt er zu, bevor ein Dach da ist: zwei Treffer.
NEAR_DAMAGE = 140
NEAR_STARTS = ((0.5, 0.5), (0.9, 0.9), (0.5, 1.5), (-0.6, -0.6), (1.7, 1.7))


def stat(lab, name: str, criterion: str) -> int:
    lab.rc(f"scoreboard objectives add {name} {criterion}")
    match = re.search(r"has (\d+)", lab.rc(f"scoreboard players get {BOT} {name}")[0])
    return int(match[1]) if match else 0


def life(lab) -> float | None:
    """Leben des Endermans, None: keiner da. Eine Abfrage: zwischen zweien kann er sterben."""
    answer = lab.rc("data get entity @e[type=minecraft:enderman,limit=1] Health")[0]
    if "No entity was found" in answer:
        return None
    return float(re.search(r"(-?[\d.]+)f", answer)[1])


def under_roof(lab) -> bool:
    return any("passed" in lab.rc(f"execute at {BOT} if block ~ ~2 ~ minecraft:{block}")[0]
               for block in ("cobblestone", "stone"))


def angry_one(lab, roof: bool, at: tuple[float, float] = (10.5, 0.5), near: bool = False) -> dict:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set 18000", "weather clear",
           "gamerule doDaylightCycle false", "gamerule mobGriefing false",
           f"fill -24 {GROUND - 1} -12 36 {GROUND - 1} 12 minecraft:grass_block",
           f"fill -24 {GROUND} -12 36 {GROUND + 8} 12 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 -90 0",
           f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"give {BOT} minecraft:iron_sword", f"give {BOT} minecraft:cooked_beef 16")
    if roof:
        x, z = STANDING
        lab.rc(f"fill {x - 1} {GROUND + 2} {z - 1} {x + 1} {GROUND + 2} {z + 1} minecraft:stone",
               f"fill {x - 1} {GROUND} {z - 1} {x - 1} {GROUND + 1} {z - 1} minecraft:stone")
    else:
        lab.rc(f"give {BOT} minecraft:cobblestone 32")
    time.sleep(1)
    uuid = re.search(r"\[I;[^\]]*\]", lab.rc(f"data get entity {BOT} UUID")[0])[0].replace(" ", "")
    deaths, damage = lab.deaths(BOT), hurt(lab)
    kills = stat(lab, "labEnderman", "minecraft.killed:minecraft.enderman")
    lab.rc("difficulty normal", f"summon minecraft:enderman {at[0]} {GROUND} {at[1]} "
                                f"{{PersistenceRequired:1b,AngerTime:6000,AngryAt:{uuid}}}")
    order(lab, f"goto {ROOF_GOAL} {GROUND} 0")
    start, health, under, came, arrived = time.time(), 40.0, False, False, False
    hits_under = hits_open = 0
    while time.time() - start < ROOF_TIMEOUT and not arrived and lab.deaths(BOT) == deaths:
        was, under = under, under_roof(lab)
        left = life(lab)
        alive = left is not None
        came = came or count(lab, "@e[type=minecraft:enderman,distance=..4]", f"at {BOT} ") > 0
        now = left or 0.0
        if now < health:  # ein Treffer (oder der Tod) seit der letzten Messung
            if under or was:
                hits_under += 1
            else:
                hits_open += 1
        health = now
        pos = state(lab).get("pos")
        arrived = not alive and bool(pos) and abs(pos[0] - ROOF_GOAL - 0.5) < 1.5
        time.sleep(0.2)
    seconds = round(time.time() - start, 1)
    killed = stat(lab, "labEnderman", "minecraft.killed:minecraft.enderman") - kills
    damage = hurt(lab) - damage
    died = lab.deaths(BOT) > deaths
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "gamerule mobGriefing true")
    ok = (came and killed == 1 and hits_under > 0 and (near or hits_open == 0)
          and damage <= (NEAR_DAMAGE if near else ROOF_DAMAGE) and not died and arrived)
    return {"ok": ok, "came": came, "killed": killed, "hits_under_roof": hits_under, "hits_open": hits_open,
            "damage": damage / 10, "died": died, "arrived": arrived, "seconds": seconds}


def next_to_him(lab) -> dict:
    rounds = {str(at): angry_one(lab, False, at, near=True) for at in NEAR_STARTS}
    return {"ok": all(one["ok"] for one in rounds.values()),
            **{at: one if not one["ok"] else [one["damage"], one["seconds"]] for at, one in rounds.items()}}


ROOF = {"Wuetender Enderman": lambda lab: angry_one(lab, False),
        "Dach steht schon": lambda lab: angry_one(lab, True),
        "Enderman steht neben ihm": next_to_him}
