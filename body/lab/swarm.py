"""U2.6: ein Schwarm Zombified Piglins, Ausruestung wie in run-46: er muss ihn ueberleben."""
from __future__ import annotations

import time

from portal import BOT, send

LIMIT = 75
MOBS = 16         # mit 6 gewinnt er auch am Boden, mit 10 mal so, mal so
ARMOR = (("head", "golden_helmet"), ("chest", "diamond_chestplate"), ("legs", "diamond_leggings"),
         ("feet", "diamond_boots"))
KIT = ("diamond_sword", "diamond_pickaxe", "cooked_beef 9", "cobblestone 64", "cobblestone 43")
RING = [(x, z) for x in (-3, 0, 3) for z in (-3, 0, 3) if x or z] + [(x, z) for x in (-5, 5) for z in (-4, -2, 2, 4)]


def swarm(lab) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doMobSpawning false",
           f"clear {BOT}", f"effect clear {BOT}",
           "fill -40 -61 -40 40 -61 40 minecraft:netherrack", "fill -40 -60 -40 40 -50 40 minecraft:air",
           f"tp {BOT} 0.5 -60 0.5 0 0", f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"effect give {BOT} minecraft:saturation 1 20 true")
    time.sleep(2)
    lab.rc("difficulty easy", *(f"item replace entity {BOT} armor.{slot} with minecraft:{item}" for slot, item in ARMOR),
           f"item replace entity {BOT} weapon.offhand with minecraft:shield",
           *(f"give {BOT} minecraft:{item}" for item in KIT))
    deaths = lab.deaths(BOT)
    send(lab, "@gamer")
    time.sleep(2)
    lab.rc(*(f"execute at {BOT} run summon minecraft:zombified_piglin ~{x} ~ ~{z} "
             '{IsBaby:0b,HandItems:[{id:"minecraft:golden_sword",count:1},{}]}' for x, z in RING[:MOBS]))
    time.sleep(0.5)
    # Ein Treffer vom Spieler macht sie wuetend, so wie im echten Spiel.
    lab.rc(f"execute as @e[type=zombified_piglin] run damage @s 1 minecraft:player_attack by {BOT}")
    start, low, died = time.time(), 20.0, False
    while time.time() - start < LIMIT and not died:
        time.sleep(0.5)
        died = lab.deaths(BOT) > deaths
        if not died:
            low = min(low, lab.number(BOT, "Health"))
    health = 0.0 if died else lab.number(BOT, "Health")
    left = int("".join(c for c in lab.rc("execute if entity @e[type=zombified_piglin]")[0] if c.isdigit()) or 0)
    seconds = round(time.time() - start, 1)
    lab.rc("difficulty peaceful", "kill @e[type=!player]")
    lab.wait(lambda: lab.number(BOT, "Health") > 0, 20, "Bot erscheint nach dem Tod nicht wieder")
    send(lab, "@stop")
    lab.rc("gamerule doMobSpawning true")
    return {"ok": not died and health >= 10, "died": died, "low": round(low, 1), "health": round(health, 1),
            "left": left, "seconds": seconds}


SWARM = {"Schwarm Zombified Piglins": swarm}
