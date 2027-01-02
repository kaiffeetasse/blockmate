"""U2.3: mit wenig Leben weitermachen, solange kein Gegner in Sicht ist (Stillstand in Lauf 6)."""
from __future__ import annotations

import math
import time

from portal import BOT, send, where

TIMEOUT = 60
AWAY = 10             # so weit muss er vom Start wegkommen
LOW = 10              # bis hierhin gilt der Bot als verletzt
KIT = ("diamond_pickaxe", "diamond_sword", "flint_and_steel", "water_bucket", "cobblestone 32")
# Ein Zombie in einem geschlossenen Steinkasten, 12 Blöcke weiter: nah, aber er sieht den Bot nicht.
BOX = ("fill 11 -60 -1 13 -57 1 minecraft:stone hollow",
       "summon minecraft:zombie 12 -59 0 {PersistenceRequired:1b}")


def judge(track: list[list[float]], health: float, died: bool) -> dict:
    """Grün: die ganze Zeit verletzt, nicht gestorben und trotzdem losgelaufen."""
    moved = round(max((math.dist(track[0], pos) for pos in track), default=0), 1)
    return {"ok": moved > AWAY and health <= LOW and not died, "moved": moved, "health": health, "died": died}


def scene(damage: int, shield: bool, setup: tuple[str, ...] = ()):
    def play(lab) -> dict:
        send(lab, "@stop")
        # Bei Tag: nachts mauert er sich seit U9.2 ein und wartet auf den Morgen, das ist hier nicht die Frage.
        lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", f"clear {BOT}",
               "fill 11 -60 -1 13 -57 1 minecraft:air", f"tp {BOT} 0 -60 0 0 0", f"effect clear {BOT}",
               f"effect give {BOT} minecraft:instant_health 1 10 true",
               f"effect give {BOT} minecraft:saturation 1 20 true")
        time.sleep(2)
        # Ohne Essen und ohne Heilung bleibt er verletzt, wie im Lauf.
        lab.rc("difficulty easy", "gamerule naturalRegeneration false", f"effect clear {BOT}",
               *(f"give {BOT} minecraft:{item}" for item in KIT), *setup)
        if shield:
            lab.rc(f"item replace entity {BOT} weapon.offhand with minecraft:shield")
        if damage:
            lab.rc(f"damage {BOT} {damage} minecraft:generic")
        time.sleep(2)
        deaths, start, track = lab.deaths(BOT), time.time(), [where(lab)[1]]
        health, died = lab.number(BOT, "Health"), False
        send(lab, "@gamer")
        while time.time() - start < TIMEOUT and not died and not judge(track, 0, False)["ok"]:
            time.sleep(0.5)
            track.append(where(lab)[1])
            died = lab.deaths(BOT) > deaths
            health = max(health, lab.number(BOT, "Health"))
        send(lab, "@stop")
        lab.rc("gamerule naturalRegeneration true")
        return {**judge(track, health, died), "seconds": round(time.time() - start, 1)}
    return play


def far_enemy(lab) -> dict:
    """U2.7: run-46 floh neun Minuten vor einem Skelett, das weit weg war und nicht naeher kam."""
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", f"clear {BOT}", f"effect clear {BOT}",
           "fill -45 -60 -5 30 -56 5 minecraft:air", f"tp {BOT} 0.5 -60 0.5 -90 0",
           f"effect give {BOT} minecraft:instant_health 1 10 true")
    time.sleep(2)
    lab.rc("difficulty easy", "gamerule naturalRegeneration false", f"damage {BOT} 16.5 minecraft:generic",
           "summon minecraft:skeleton 25.5 -60 0.5 {NoAI:1b,PersistenceRequired:1b,Rotation:[90f,0f],"
           'ArmorItems:[{},{},{},{id:"minecraft:iron_helmet",count:1}]}')
    time.sleep(2)
    start, x = time.time(), 0.0
    send(lab, "@goto -40 -60 0")
    while time.time() - start < TIMEOUT and x > -38:
        time.sleep(0.5)
        x = lab.number(BOT, "Pos[0]")
    send(lab, "@stop")
    lab.rc("gamerule naturalRegeneration true", "difficulty peaceful", "kill @e[type=skeleton]",
           f"effect give {BOT} minecraft:instant_health 1 10 true")
    return {"ok": x <= -38, "x": round(x, 1), "seconds": round(time.time() - start, 1)}


SCENES = {"ohne Schild": scene(14, shield=False), "mit Schild": scene(14, shield=True),
          "Zombie hinter Mauern": scene(14, shield=False, setup=BOX)}
# Gegenprobe, zählt nicht und muss "moved" über 10 zeigen: gesund lief er schon immer los.
CONTROL = {"gesund": scene(0, shield=False)}
FAR = {"Gegner weit weg": far_enemy}
