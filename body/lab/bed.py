"""U9.4: Ein Bett in der Naehe haelt ihn nicht fest.

Nach run-35 in einer Trial Chamber: nachts versuchte er acht Minuten lang, ein Bett zu benutzen, an das er nicht
herankam. Und bei Gewitter am Tag heisst es "schlafen", die Schlafaufgabe ist am Tag aber sofort fertig.
"""
from __future__ import annotations

import time

from portal import BOT, send

GROUND = -60
GOAL = 40
TIMEOUT = 75
BED = (f"setblock 6 {GROUND} 6 minecraft:red_bed[part=foot,facing=south]",
       f"setblock 6 {GROUND} 7 minecraft:red_bed[part=head,facing=south]")


def walk(lab, *world: str, bed: tuple[str, ...] = BED) -> dict:
    """Er soll nach Osten gehen; ok, wenn er trotz Bett ankommt."""
    send(lab, "@idle")  # nach @stop merkt er nicht, dass es wieder Tag ist
    lab.rc("difficulty peaceful", "gamerule doMobSpawning false", "kill @e[type=!player]", f"clear {BOT}",
           "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "weather clear", "time set 6000",
           f"fill -10 {GROUND} -10 50 {GROUND + 6} 12 minecraft:air", f"tp {BOT} 0.5 {GROUND} 0.5 -90 0",
           f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(1)
    lab.rc(*world, *bed)
    time.sleep(3)  # der Blockscanner muss das Bett kennen
    mark, start, x = lab.mark(), time.time(), 0.0
    send(lab, f"@goto {GOAL} {GROUND} 0")
    while time.time() - start < TIMEOUT and x < GOAL - 2:
        time.sleep(0.5)
        x = lab.number(BOT, "Pos[0]")
    seconds = round(time.time() - start, 1)
    tried = sum("blacklisting and wandering" in line for line in lab.lines(mark))
    send(lab, "@stop")
    lab.rc("gamerule doDaylightCycle false", "weather clear", "time set 6000", "gamerule doWeatherCycle true", "gamerule doMobSpawning true",
           f"fill -10 {GROUND} -10 50 {GROUND + 6} 12 minecraft:air")
    return {"ok": x >= GOAL - 2, "x": round(x, 1), "tried": tried, "seconds": seconds}


def storm(lab) -> dict:
    # Schlafen beendet das Gewitter nur, wenn Tag und Wetter laufen.
    return walk(lab, "gamerule doDaylightCycle true", "gamerule doWeatherCycle true", "weather thunder")


def out_of_reach(lab) -> dict:
    """Unter der Erde arbeitet er nachts weiter, das Bett liegt hinter Bedrock."""
    return walk(lab, "time set 14000", f"fill -10 {GROUND + 5} -10 50 {GROUND + 5} 12 minecraft:stone",
                f"fill 4 {GROUND} 4 8 {GROUND + 3} 9 minecraft:bedrock")


def storm_without_bed(lab) -> dict:
    """U9.5: run-46 mauerte sich bei Gewitter am Tag ein, bis der Lauf als Stillstand endete."""
    return walk(lab, f"give {BOT} minecraft:cobblestone 32", "weather thunder", bed=())


def storm_at_dawn(lab) -> dict:
    """U9.5: Er hat sich nachts eingemauert, am Morgen gewittert es."""
    return walk(lab, f"give {BOT} minecraft:cobblestone 32", f"give {BOT} minecraft:stone_pickaxe",
                "gamerule doDaylightCycle true", "time set 22700",
                "weather thunder", bed=())


SCENES = {"Gewitter am Tag": storm, "Bett hinter Bedrock": out_of_reach}
STORM = {"Gewitter am Tag ohne Bett": storm_without_bed, "Gewitter am Morgen": storm_at_dawn}
