"""U7.12: Zwischen zwei Zielen pendeln, bis der Lauf zu Ende ist.

Gesehen beim Nachstellen von run-35 in einer echten Trial Chamber (dort war es nicht die Ursache): Eisen zaehlt 1050/Abstand im Quadrat, ein Huhn 1221/Abstand.
Der Weg zum Eisen fuehrt zuerst davon weg, unterwegs gewinnt das Huhn, auf dem Weg dorthin wieder das Eisen.
Hier: ein Tunnel aus Bedrock, das Eisen hinter seiner Wand, der Zugang am Ostende, das Huhn weit im Westen.
"""
from __future__ import annotations

import time

from portal import BOT, send
from talk import amount

GROUND = -60
END = 14            # Ostende des Tunnels, dort geht es zum Eisen
TIMEOUT = 75        # der Weg zum Eisen dauert unter 15 s
KIT = ("stone_pickaxe", "stone_axe", "stone_sword", "stone_shovel", "stone_hoe", "cooked_mutton 7", "cooked_porkchop 4",
       "coal 8", "cobblestone 64", "crafting_table", "furnace", "oak_log 10")


def two_goals(lab) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "gamerule doMobSpawning false", "kill @e[type=!player]", "time set day",
           "gamerule doDaylightCycle false", f"clear {BOT}", f"effect clear {BOT}",
           f"fill -{END} {GROUND - 1} -6 {END + 1} {GROUND + 3} 2 minecraft:bedrock",
           f"fill -{END} {GROUND} 0 {END} {GROUND + 1} 0 minecraft:air",
           f"fill {END} {GROUND} -4 {END} {GROUND + 1} 0 minecraft:air",
           f"fill 1 {GROUND} -4 {END} {GROUND + 1} -4 minecraft:air",
           # Luft ueber dem Erz: sonst bleibt eine 1 hohe Nische, und ob er das Eisen darin erreicht, ist Zufall.
           f"setblock 0 {GROUND + 1} -4 minecraft:air", f"setblock 0 {GROUND} -4 minecraft:iron_ore",
           f"summon minecraft:chicken -80 {GROUND} 0 {{NoAI:1b,PersistenceRequired:1b}}",
           f"tp {BOT} 4.5 {GROUND} 0.5 -90 0", *(f"give {BOT} minecraft:{item}" for item in KIT))
    time.sleep(2)
    send(lab, "@gamer")
    start, iron, west, turns, last, way = time.time(), 0, False, 0, 4.5, 0
    while time.time() - start < TIMEOUT and not iron and not west:
        time.sleep(0.5)
        iron = amount(lab, BOT, "raw_iron") + amount(lab, BOT, "iron_ingot")
        x = lab.number(BOT, "Pos[0]")
        west = x < -40
        if abs(x - last) > 1:
            turns += way * (x - last) < 0
            way, last = (1 if x > last else -1), x
    seconds = round(time.time() - start, 1)
    send(lab, "@stop")
    lab.rc("kill @e[type=!player]", f"tp {BOT} 0 {GROUND + 5} 0",
           f"fill -{END} {GROUND - 1} -6 {END + 1} {GROUND - 1} 2 minecraft:grass_block",
           f"fill -{END} {GROUND} -6 {END + 1} {GROUND + 3} 2 minecraft:air", "gamerule doMobSpawning true")
    return {"ok": iron > 0 or west, "iron": iron, "west": west, "turns": turns, "x": round(last, 1), "seconds": seconds}


SCENES = {"Eisen oder Huhn": two_goals}
