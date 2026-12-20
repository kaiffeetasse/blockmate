"""U2.2: wenig Leben und ein Gegner: weglaufen, einmauern, heilen, weiter."""
from __future__ import annotations

import math
import time

import eat
from portal import BOT, send, where

TIMEOUT = 150
AWAY = 8           # so weit muss er vor dem Einmauern vom Start weg sein
LOW = 10           # bis hierhin gilt er als verletzt (Wounded.LOW)
CONTINUE = 5       # so weit muss er nach dem Heilen wieder laufen
WALL_BLOCKS = 4    # so viele Bloecke stehen um ihn herum, wenn er eingemauert ist
EAT_LIMIT = 6      # ein Bissen dauert 1,6 Sekunden
KIT = ("diamond_pickaxe", "diamond_sword", "cobblestone 32", "cooked_beef 16")
ZOMBIE = "summon minecraft:zombie 8 -60 0 {PersistenceRequired:1b}"


def judge(died: bool, away: bool, walled: bool, healed: bool, continued: bool) -> dict:
    ok = not died and away and walled and healed and continued
    return {"ok": ok, "died": died, "away": away, "walled": walled, "healed": healed, "continued": continued}


def wall_around(lab, pos) -> int:
    x, y, z = math.floor(pos[0]), math.floor(pos[1] + 0.01), math.floor(pos[2])
    count = 0
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for dy in (0, 1):
            line = lab.rc(f"execute if block {x + dx} {y + dy} {z + dz} minecraft:cobblestone")[0]
            if "passed" in line:
                count += 1
    return count


def dirt_around(lab) -> int:
    x, y, z = (math.floor(v + 0.01) for v in where(lab)[1])
    cells = [(x + dx, y + dy, z + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in (0, 1)]
    return sum("passed" in lab.rc(f"execute if block {a} {b} {c} minecraft:dirt")[0] for a, b, c in cells)


def retreat_and_heal(lab) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set 18000", f"clear {BOT}",
           "fill -40 -61 -40 40 -61 40 minecraft:grass_block",
           "fill -40 -60 -40 40 -55 40 minecraft:air",
           f"tp {BOT} 0 -60 0 0 0", f"effect clear {BOT}",
           f"effect give {BOT} minecraft:instant_health 1 10 true")
    time.sleep(2)
    # Heilung aus, damit er bis zur Mauer wirklich verletzt bleibt (wie im echten Lauf).
    lab.rc("difficulty easy", "gamerule naturalRegeneration false",
           f"effect clear {BOT}",
           *(f"give {BOT} minecraft:{item}" for item in KIT),
           ZOMBIE)
    time.sleep(2)
    lab.rc(f"damage {BOT} 15 minecraft:generic")
    deaths, start = lab.deaths(BOT), time.time()
    start_pos = where(lab)[1][:]
    away = walled = healed = continued = died = False
    wall_pos = None
    health_max = 0.0
    send(lab, "@gamer")
    while time.time() - start < TIMEOUT and not died:
        time.sleep(0.5)
        pos = where(lab)[1]
        if not away and math.dist(pos, start_pos) >= AWAY:
            away = True
        health = lab.number(BOT, "Health")
        if not walled and wall_around(lab, pos) >= WALL_BLOCKS:
            walled, wall_pos = True, pos[:]
            lab.rc("gamerule naturalRegeneration true")
        if walled:
            health_max = max(health_max, health)
            if not healed and health > LOW:
                healed = True
            if healed and math.dist(pos, wall_pos) >= CONTINUE:
                continued = True
                break
        died = lab.deaths(BOT) > deaths
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "gamerule naturalRegeneration true", "kill @e[type=zombie]")
    return {**judge(died, away, walled, healed, continued), "seconds": round(time.time() - start, 1),
            "health": round(health_max, 1)}


def hit_while_leaving(lab) -> dict:
    """Geheilt baut er die Mauer ab und wird wieder getroffen: essen statt stur weitergraben."""
    send(lab, "@idle")  # nach @stop verteidigt er sich nicht
    lab.rc("fill -40 -61 -40 40 -61 40 minecraft:grass_block", "fill -40 -60 -40 40 -55 40 minecraft:air")
    eat.prepare(lab)  # 7 Leben, hungrig, Erde dabei, kein Essen
    lab.rc("gamerule naturalRegeneration false", ZOMBIE)
    lab.wait(lambda: dirt_around(lab) >= 2 * WALL_BLOCKS, 60, "Er mauert sich nicht ein")
    lab.rc("kill @e[type=zombie]", f"effect give {BOT} minecraft:instant_health 1 10 true")
    lab.wait(lambda: dirt_around(lab) < 2 * WALL_BLOCKS, 30, "Er kommt nicht heraus")
    deaths = lab.deaths(BOT)
    lab.rc(f"give {BOT} minecraft:cooked_rabbit 3", f"damage {BOT} 13 minecraft:generic",
           f"execute at {BOT} run {eat.ONE[0]}")
    start, ate, died = time.time(), False, False
    while time.time() - start < EAT_LIMIT and not ate and not died:
        time.sleep(0.3)
        died = lab.deaths(BOT) > deaths
        ate = not died and lab.number(BOT, "foodLevel") > 16
    seconds = round(time.time() - start, 1)
    # Der Rueckzug muss zu Ende sein, sonst laeuft er in den naechsten Durchgang hinein.
    lab.wait(lambda: lab.number(BOT, "Health") > 0, 20, "Bot erscheint nach dem Tod nicht wieder")
    lab.rc("difficulty peaceful", "gamerule naturalRegeneration true", f"clear {BOT}",
           "fill -40 -60 -40 40 -55 40 minecraft:air", f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"effect give {BOT} minecraft:saturation 1 20 true")
    time.sleep(3)
    return {"ok": ate and not died, "ate": ate, "died": died, "seconds": seconds}


SCENES = {"Rueckzug und heilen": retreat_and_heal, "beim Herauskommen getroffen": hit_while_leaving}
