"""E7.2: Gold gegen Enderperlen bei den Piglins, mit Goldruestung und ohne dass einer boese wird.

Zufall darf nicht entscheiden: je Tausch 10/459 auf 2 bis 4 Perlen (Beutetabelle piglin_bartering). Gewollt sind 2,
also genuegt ein Treffer. Mit 384 Barren geht eine Runde mit (449/459)^384 = 0,02 % Pech leer aus.
"""
from __future__ import annotations

import re
import time

from talk import amount

BOT = "LabBot"
GROUND = -60
SECONDS = 180
PEARLS = 2
GOLD = 384
ADULTS, BABIES = 24, 3
PIGLIN = "{IsImmuneToZombification:1b,PersistenceRequired:1b,CannotHunt:1b,IsBaby:%db}"


def count(lab, selector: str) -> int:
    match = re.search(r"count: (\d+)", lab.rc(f"execute if entity @e[{selector}]")[0])
    return int(match[1]) if match else 0


def damage_taken(lab) -> int:
    lab.rc("scoreboard objectives add labHurt minecraft.custom:minecraft.damage_taken")
    match = re.search(r"has (\d+)", lab.rc(f"scoreboard players get {BOT} labHurt")[0])
    return int(match[1]) if match else 0


def send(lab, command: str) -> None:
    (lab.client / "altoclef/command.txt").write_text(command)
    lab.wait(lambda: not (lab.client / "altoclef/command.txt").exists(), 20, f"Befehl nicht gelesen: {command}")


def room(lab) -> None:
    """Geschlossen: Boden, Waende, Decke. Innen 15 x 3 x 15."""
    lab.rc(f"fill -8 {GROUND - 1} -8 8 {GROUND + 3} 8 minecraft:stone hollow")


def barter(lab, worn: dict[str, str], bag: dict[str, int], pearls: int = PEARLS, seconds: float = SECONDS) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty easy", "kill @e[type=!player]", "time set day", f"clear {BOT}")
    room(lab)
    lab.rc(f"tp {BOT} 0.5 {GROUND} -5.5 0 0", "kill @e[type=!player]", f"effect clear {BOT}",
           f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"effect give {BOT} minecraft:saturation 1 20 true",
           *(f"item replace entity {BOT} armor.{piece} with minecraft:{item}" for piece, item in worn.items()),
           *(f"give {BOT} minecraft:{item} {n}" for item, n in
             {"gold_ingot": GOLD, "iron_sword": 1, "cooked_beef": 16, **bag}.items()))
    time.sleep(1.5)
    hurt, deaths = damage_taken(lab), lab.deaths(BOT)
    lab.rc(*(f"summon minecraft:piglin {i % 8 * 1.6 - 5.5} {GROUND} {i // 8 * 1.6 + 1.5} " + PIGLIN % (i >= ADULTS)
             for i in range(ADULTS + BABIES)))
    mark, start = lab.mark(), time.time()
    send(lab, f"tauschen {pearls}")
    finished, angry, hurt_now = False, 0, 0
    while time.time() - start < seconds and not finished and not angry and not hurt_now:
        time.sleep(1)
        finished = any("User task FINISHED" in line for line in lab.lines(mark))
        angry = count(lab, 'type=piglin,nbt={Brain:{memories:{"minecraft:angry_at":{}}}}')
        hurt_now = damage_taken(lab) - hurt
    took = round(time.time() - start, 1)
    time.sleep(1)  # der Server ist der Beweis, er darf nachkommen
    have, gold = amount(lab, BOT, "ender_pearl"), amount(lab, BOT, "gold_ingot")
    alive = count(lab, "type=piglin")
    damage = damage_taken(lab) - hurt  # in Zehntel Lebenspunkten
    died = lab.deaths(BOT) > deaths
    slots = len(re.findall(r"Slot: ", lab.rc(f"data get entity {BOT} Inventory")[0]))
    send(lab, "@stop")
    ok = (finished and have >= pearls and gold < GOLD and alive == ADULTS + BABIES and not angry
          and damage == 0 and not died)
    return {"pearls": have, "spent": GOLD - gold, "piglins": alive, "angry": angry, "damage": damage, "died": died,
            "finished": finished, "slots": slots, "seconds": took, "ok": ok}


# Nur ein Goldteil, wie im Lauf (BeatMinecraftTask nimmt den Goldhelm).
def gold_helmet(lab) -> dict:
    return barter(lab, {"head": "golden_helmet"}, {})


# Die Eisenstiefel kommen beim Tauschen selbst vor: sie duerfen die einzigen Goldstiefel nicht verdraengen.
def better_boots_in_bag(lab) -> dict:
    return barter(lab, {"feet": "golden_boots"}, {"iron_boots": 1})


SCENES = {"Goldhelm an": gold_helmet, "Eisenstiefel im Gepaeck": better_boots_in_bag}
