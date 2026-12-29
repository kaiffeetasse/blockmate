"""E7.3: Aus Lohenruten und Enderperlen craftet er Enderaugen, ohne Werkbank und ohne etwas zu verschwenden.

5 Augen aus 6 Perlen und 4 Ruten: dafuer braucht es genau 3 Ruten (6 Staub), es bleiben 1 Perle, 1 Rute, 1 Staub.
"""
from __future__ import annotations

import re
import time

from stuck import order, state, stop
from talk import amount

BOT = "LabBot"
GROUND = -60
SECONDS = 60
EYES = 5
GIVEN = {"ender_pearl": 6, "blaze_rod": 4}
WANT = {"ender_eye": EYES, "ender_pearl": 1, "blaze_rod": 1, "blaze_powder": 1}
FOOD = {"cooked_beef": 16}
# 31 volle Plaetze: mit Essen, Perlen und Ruten bleiben 2 frei, so viele brauchen Staub und Augen.
FILLER = {**{name: 64 for name in (
    "cobblestone", "dirt", "gravel", "sand", "netherrack", "andesite", "diorite", "granite", "oak_log", "oak_planks",
    "stick", "coal", "iron_ingot", "gold_ingot", "redstone", "lapis_lazuli", "torch", "glass", "white_wool", "bread",
    "bone", "string", "flint", "obsidian")},
    "iron_sword": 1, "iron_pickaxe": 1, "iron_axe": 1, "iron_shovel": 1, "bow": 1, "water_bucket": 1, "shears": 1}


def crafting(lab, extra: dict[str, int]) -> dict:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           f"fill -8 {GROUND - 1} -8 8 {GROUND - 1} 8 minecraft:grass_block",
           f"fill -8 {GROUND} -8 8 {GROUND + 4} 8 minecraft:air",
           f"clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0",
           *(f"give {BOT} minecraft:{item} {count}" for item, count in {**FOOD, **GIVEN, **extra}.items()))
    time.sleep(1)
    keep = {**FOOD, **extra}
    before = {item: amount(lab, BOT, item) for item in keep}
    slots = len(re.findall(r"Slot: ", lab.rc(f"data get entity {BOT} Inventory")[0]))
    deaths, start = lab.deaths(BOT), time.time()
    order(lab, f"get ender_eye {EYES}")
    status = "laeuft"
    while status == "laeuft" and time.time() - start < SECONDS:
        time.sleep(0.5)
        status = state(lab)["auftrag"]["status"]
    seconds = round(time.time() - start, 1)
    time.sleep(2)  # der Server ist der Beweis, er darf nachkommen
    have = {item: amount(lab, BOT, item) for item in WANT}
    lost = {item: [before[item], now] for item in keep if (now := amount(lab, BOT, item)) != before[item]}
    died = lab.deaths(BOT) > deaths
    stop(lab)
    full = before == keep and slots == len(keep) + len(GIVEN)
    return {"ok": full and status == "fertig" and have == WANT and not lost and not died,
            "status": status, "have": have, "lost": lost, "slots_before": slots, "died": died, "seconds": seconds}


SCENES = {"Leeres Inventar": lambda lab: crafting(lab, {}),
          "Fast volles Inventar": lambda lab: crafting(lab, FILLER)}
