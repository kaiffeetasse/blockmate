"""U5.2: mit Ausruestung gestorben: zuruecklaufen, alles einsammeln, anziehen.
U5.3: ohne laufenden Auftrag gestorben: von selbst wieder aufstehen."""
from __future__ import annotations

import re
import time

from portal import BOT, send, where
from talk import amount
from wear import worn

TIMEOUT = 15


def die_idle(lab) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "gamerule doImmediateRespawn false",
           f"tp {BOT} 0 -60 0 0 0")
    time.sleep(1)
    deaths = lab.deaths(BOT)
    lab.rc(f"kill {BOT}")
    start, died, alive = time.time(), False, False
    while time.time() - start < TIMEOUT and not alive:
        time.sleep(0.3)
        died = died or lab.deaths(BOT) > deaths
        alive = died and lab.number(BOT, "Health") > 0
    seconds = round(time.time() - start, 1)
    return {"ok": died and alive, "died": died, "alive": alive, "seconds": seconds}


SCENES = {"ohne Auftrag gestorben": die_idle}


BACK_TIMEOUT = 40


def back_for_items(lab) -> dict:
    """U5.2: stirbt mit Diamant-Zeug, steht am Spawn wieder auf und muss alles zurueckholen und anziehen."""
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", f"clear {BOT}",
           "fill -25 -61 -25 25 -61 25 minecraft:stone", "fill -25 -60 -25 25 -55 25 minecraft:air",
           "gamerule doImmediateRespawn false", "gamerule keepInventory false",
           "setworldspawn 0 -60 0", f"effect clear {BOT}",
           f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"give {BOT} minecraft:diamond_sword", f"give {BOT} minecraft:diamond_pickaxe",
           f"item replace entity {BOT} armor.chest with minecraft:diamond_chestplate",
           f"tp {BOT} 12 -60 0 0 0")
    time.sleep(1)
    send(lab, "@gamer")
    time.sleep(3)
    deaths = lab.deaths(BOT)
    _, spot = where(lab)
    had = {"sword": amount(lab, BOT, "diamond_sword"), "pickaxe": amount(lab, BOT, "diamond_pickaxe"),
           "chestplate": amount(lab, BOT, "diamond_chestplate"), "worn": worn(lab, "diamond_chestplate")}
    lab.rc(f"kill {BOT}")
    time.sleep(1)
    drops = re.search(r"count: (\d+)", lab.rc("execute if entity @e[type=minecraft:item]")[0])
    start, alive = time.time(), False
    while time.time() - start < 20 and not alive:
        time.sleep(0.3)
        alive = lab.deaths(BOT) > deaths and lab.number(BOT, "Health") > 0
    result = {"ok": False, "alive": alive, "sword": 0, "pickaxe": 0, "chestplate": 0, "worn": False}
    while alive and time.time() - start < 20 + BACK_TIMEOUT:
        time.sleep(0.5)
        have = {"sword": amount(lab, BOT, "diamond_sword"), "pickaxe": amount(lab, BOT, "diamond_pickaxe"),
                "chestplate": amount(lab, BOT, "diamond_chestplate")}
        result = {"ok": min(have.values()) >= 1 and worn(lab, "diamond_chestplate"), "alive": alive, **have,
                  "worn": worn(lab, "diamond_chestplate")}
        if result["ok"]:
            break
    send(lab, "@stop")
    return {**result, "had": had, "drops": int(drops[1]) if drops else 0,
            "seconds": round(time.time() - start, 1), "spot": [round(spot[0], 1), round(spot[2], 1)]}


BACK = {"zurueck zum Todesort": back_for_items}


NETHER = "execute in minecraft:the_nether run "
POOL = 100          # Hoehe des Lavabeckens
AGAIN_TIMEOUT = 150
MEADOW = 70         # Staemme unter 62 meidet er (Schiffswracks), der Laborboden liegt bei -60
KIT = ("diamond_sword", "diamond_pickaxe", "diamond_axe", "diamond_shovel", "shield", "flint_and_steel", "bucket 2",
       "cooked_beef 64", "cobblestone 192", "crafting_table", "furnace", "oak_log 32", "coal 32", "white_bed",
       "stone_axe", "stone_shovel", "stone_sword", "golden_helmet")
ARMOR = {"head": "diamond_helmet", "chest": "diamond_chestplate", "legs": "diamond_leggings", "feet": "diamond_boots"}


def start_again(lab) -> dict:
    """U5.4: run-34 starb zweimal in der Lava im Nether und ging mit Erde und Steinhacke zurueck. Fertig ausgeruestet
    zum Nether losgeschickt, stirbt er dort in Lava. Danach muss er sich neu ausruesten.
    Gemessen an Schwert und Axt aus Stein: eine Hacke macht er auch, wenn er nur Baumaterial fuer den Nether sammelt."""
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", f"clear {BOT}", f"effect clear {BOT}", "time set day",
           "gamerule doDaylightCycle false", "gamerule doImmediateRespawn false", "gamerule keepInventory false",
           f"fill -25 {MEADOW - 1} -25 25 {MEADOW - 1} 25 minecraft:grass_block",
           # Holz am Boden statt Baeume: in 1 von 8 Runden stand die Werkbank oben im Baum, 100 s verloren (ROADMAP U5)
           f"fill 6 {MEADOW} 6 8 {MEADOW + 1} 8 minecraft:oak_log",
           f"fill -9 {MEADOW} -9 -5 {MEADOW + 1} -5 minecraft:stone",
           f"setworldspawn 0 {MEADOW} 0", f"spawnpoint {BOT} 0 {MEADOW} 0",
           f"{NETHER}forceload add -16 -16 15 15", f"tp {BOT} 0 {MEADOW} 0 0 0",
           f"effect give {BOT} minecraft:instant_health 1 10 true", *(f"give {BOT} minecraft:{item}" for item in KIT),
           *(f"item replace entity {BOT} armor.{slot} with minecraft:{item}" for slot, item in ARMOR.items()))
    lab.wait(lambda: "passed" in lab.rc("execute in minecraft:the_nether if loaded -16 100 -16 "
                                        "if loaded 15 100 15")[0], 60, "Nether laedt nicht")
    lab.rc(f"{NETHER}fill -8 {POOL - 1} -8 8 {POOL + 5} 8 minecraft:bedrock hollow",
           f"{NETHER}fill -7 {POOL} -7 7 {POOL + 2} 7 minecraft:lava")
    mark, start, ready = lab.mark(), time.time(), False
    send(lab, "@gamer")
    while time.time() - start < 40 and not ready:   # erst mit "Going to Nether" ist die Sammelliste leer
        time.sleep(0.5)
        ready = any("Going to Nether" in line for line in lab.lines(mark))
    deaths = lab.deaths(BOT)
    lab.rc(f"clear {BOT}", "kill @e[type=minecraft:item]", f"{NETHER}tp {BOT} 0.5 {POOL + 1} 0.5")
    start, alive = time.time(), False
    while time.time() - start < 40 and not alive:
        time.sleep(0.3)
        alive = lab.deaths(BOT) > deaths and lab.number(BOT, "Health") > 0
    start, sword, axe = time.time(), 0, 0
    while alive and not (sword and axe) and time.time() - start < AGAIN_TIMEOUT:
        time.sleep(0.5)
        sword, axe = amount(lab, BOT, "stone_sword"), amount(lab, BOT, "stone_axe")
    seconds = round(time.time() - start, 1)
    send(lab, "@stop")
    lab.rc(f"{NETHER}fill -8 {POOL - 1} -8 8 {POOL + 5} 8 minecraft:air", f"{NETHER}forceload remove all",
           f"tp {BOT} 0 -60 0", f"fill -25 {MEADOW - 1} -25 25 {MEADOW + 11} 25 minecraft:air",
           "setworldspawn 0 -60 0", f"spawnpoint {BOT} 0 -60 0", f"clear {BOT}")
    return {"ok": ready and alive and min(sword, axe) > 0, "ready": ready, "alive": alive, "sword": sword, "axe": axe,
            "seconds": seconds}


AGAIN = {"in der Lava im Nether gestorben": start_again}


ATTACK_SECONDS = 6


def attacked(lab) -> dict:
    """U5.5: wie U5.2, aber auf dem Weg zurueck stoert ihn ein Zombie. Die Abwehr unterbricht den Rueckweg.
    Nach ATTACK_SECONDS ist der Zombie weg: ohne Waffe flieht er vor ihm, um den Kampf geht es hier nicht."""
    send(lab, "@stop")
    lab.rc("difficulty easy", "gamerule doMobSpawning false", "kill @e[type=!player]", f"clear {BOT}", "time set day",
           "gamerule doDaylightCycle false",
           "fill -25 -61 -25 25 -61 25 minecraft:stone", "fill -25 -60 -25 25 -55 25 minecraft:air",
           "gamerule doImmediateRespawn false", "gamerule keepInventory false", "setworldspawn 0 -60 0",
           f"spawnpoint {BOT} 0 -60 0", f"effect clear {BOT}", f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"give {BOT} minecraft:diamond_sword", f"give {BOT} minecraft:diamond_pickaxe",
           f"item replace entity {BOT} armor.chest with minecraft:diamond_chestplate", f"tp {BOT} 22 -60 0 0 0")
    time.sleep(1)
    send(lab, "@gamer")
    time.sleep(3)
    deaths = lab.deaths(BOT)
    lab.rc(f"kill {BOT}",
           'summon minecraft:zombie 10 -60 1 {NoAI:1b,Health:1f,PersistenceRequired:1b,'
           'ArmorItems:[{},{},{},{id:"minecraft:leather_helmet",count:1}]}')
    start, alive = time.time(), False
    while time.time() - start < 20 and not alive:
        time.sleep(0.3)
        alive = lab.deaths(BOT) > deaths and lab.number(BOT, "Health") > 0
    start, have, on, met = time.time(), {}, False, False
    while alive and time.time() - start < BACK_TIMEOUT and not on:
        time.sleep(0.5)
        met = met or lab.number(BOT, "Pos[0]") < -2   # er kehrt vor dem Zombie um, weg von den Sachen
        if time.time() - start > ATTACK_SECONDS:
            lab.rc("kill @e[type=minecraft:zombie]")
        have = {item: amount(lab, BOT, f"diamond_{item}") for item in ("sword", "pickaxe", "chestplate")}
        on = min(have.values()) >= 1 and worn(lab, "diamond_chestplate")
    seconds = round(time.time() - start, 1)
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "gamerule doMobSpawning true", "kill @e[type=!player]")
    return {"ok": alive and met and on, "alive": alive, "met": met, **have, "worn": on, "seconds": seconds}


ATTACKED = {"Zombie auf dem Rueckweg": attacked}
