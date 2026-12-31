"""U6.2: Wertvolles in die Truhe legen und wiederfinden.

Lauf 1 verlor 14 Augen von Ender in Lava. Der Bot soll Augen, Diamanten und Blaze in eine eigene Truhe
legen und den Rest (Essen, Fackeln, Wasser, eiserne Hacke) dabehalten; spaeter holt er die Augen aus
derselben Truhe wieder heraus.
"""
from __future__ import annotations

import json
import re
import time
import urllib.request

from stuck import order, stop
from world import API_PORT

BOT = "LabBot"
GROUND = -60


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -12 -61 -12 12 -61 12 minecraft:grass_block",
           "fill -12 -60 -12 12 -52 12 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def inventory(lab) -> dict:
    """Was der Bot im Inventar hat, aus dem Koerper-Zustand."""
    request = urllib.request.Request(f"http://127.0.0.1:{API_PORT}/zustand",
                                     headers={"X-Blockmate-Token": lab.api_token})
    with urllib.request.urlopen(request, timeout=10) as answer:
        data = json.load(answer)
    return data.get("inventar") or {}


def chest_pos(lab) -> tuple[int, int, int] | None:
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            for dy in (0, 1, -1):
                pos = (dx, GROUND + dy, dz)
                if "passed" in lab.rc(f"execute if block {pos[0]} {pos[1]} {pos[2]} minecraft:chest")[0]:
                    return pos
    return None


def content(lab, pos: tuple[int, int, int], item: str) -> int:
    text = lab.rc(f"data get block {' '.join(map(str, pos))} Items")[0]
    if "block data" not in text:
        return -1 if "not a block entity" in text else 0
    return sum(int(found[0] or found[1]) for found in re.findall(
        rf'count: (\d+), (?:Slot: \d+b, )?id: "minecraft:{item}"|id: "minecraft:{item}", count: (\d+)', text))


def security(lab) -> dict:
    reset(lab)
    lab.rc(f"give {BOT} minecraft:ender_eye 6", f"give {BOT} minecraft:diamond 4",
           f"give {BOT} minecraft:blaze_rod 2", f"give {BOT} minecraft:cooked_beef 16",
           f"give {BOT} minecraft:torch 8", f"give {BOT} minecraft:iron_pickaxe 1",
           f"give {BOT} minecraft:water_bucket 1", f"give {BOT} minecraft:chest 1")
    time.sleep(1)
    start = time.time()
    order(lab, "secure")
    spot = None
    while time.time() - start < 60:
        time.sleep(0.5)
        spot = chest_pos(lab)
        if spot and content(lab, spot, "ender_eye") == 6 and content(lab, spot, "diamond") == 4 \
                and content(lab, spot, "blaze_rod") == 2:
            break
    time.sleep(0.5)
    spot = spot or chest_pos(lab)
    eyes = content(lab, spot, "ender_eye") if spot else -1
    diamonds = content(lab, spot, "diamond") if spot else -1
    blaze = content(lab, spot, "blaze_rod") if spot else -1
    chest_beef = content(lab, spot, "cooked_beef") if spot else -1
    bag = inventory(lab)
    secure_seconds = round(time.time() - start, 1)
    kept_along = "cooked_beef" in json.dumps(bag)
    back = 0
    if spot:
        order(lab, f"take {spot[0]} {spot[1]} {spot[2]} ender_eye 6")
        deadline = time.time() + 30
        while time.time() < deadline:
            time.sleep(0.5)
            back = content(lab, spot, "ender_eye")
            if back == 0:
                break
        time.sleep(0.5)
        back = content(lab, spot, "ender_eye")
    stop(lab)
    reset(lab)
    ok = (spot is not None and eyes == 6 and diamonds == 4 and blaze == 2 and chest_beef == 0 and kept_along
          and back == 0)
    return {"ok": ok, "chest": list(spot) if spot else None, "eyes": eyes, "diamonds": diamonds,
            "blaze": blaze, "beef_in_chest": chest_beef, "beef_in_bag": kept_along, "eyes_after_take": back,
            "seconds": secure_seconds}


def risky_trip(lab) -> dict:
    """U6.3: Er geht in den Nether - vorher legt er die Wertsachen von sich aus in eine Truhe."""
    from talk import ask, prepare

    kai = prepare(lab)
    lab.rc("gamerule doDaylightCycle false", "time set day")
    lab.rc(f"give {BOT} minecraft:ender_eye 6", f"give {BOT} minecraft:diamond 4",
           f"give {BOT} minecraft:chest 1", f"give {BOT} minecraft:bread 8")
    time.sleep(1)
    start = time.time()
    try:
        ask(kai, "geh in den nether", "On it", 10)
    except Exception:
        pass
    spot = None
    while time.time() - start < 90:
        time.sleep(0.5)
        spot = chest_pos(lab)
        if spot and content(lab, spot, "ender_eye") == 6:
            break
    seconds = round(time.time() - start, 1)
    eyes = content(lab, spot, "ender_eye") if spot else -1
    stop(lab)
    time.sleep(1)
    reset(lab)
    return {"ok": eyes == 6, "chest": list(spot) if spot else None, "eyes": eyes, "seconds": seconds}


SECURE = {"Wertsachen in die Truhe": security, "Wertsachen vor dem Nether": risky_trip}


def only_tools(lab) -> dict:
    """U6.4 (run-39): the diamonds go into the chest, the only pickaxe and the only sword stay with him."""
    from talk import amount, ask, prepare

    kai = prepare(lab)
    lab.rc("gamerule doDaylightCycle false", "time set day")
    lab.rc(f"give {BOT} minecraft:diamond_pickaxe 1", f"give {BOT} minecraft:diamond_sword 1",
           f"give {BOT} minecraft:diamond 3", f"give {BOT} minecraft:chest 1", f"give {BOT} minecraft:bread 8")
    time.sleep(1)
    start = time.time()
    try:
        ask(kai, "geh in den nether", "On it", 10)
    except Exception:
        pass
    spot, diamonds = None, -1
    while time.time() - start < 90 and diamonds != 3:
        time.sleep(0.5)
        spot = chest_pos(lab)
        diamonds = content(lab, spot, "diamond") if spot else -1
    seconds = round(time.time() - start, 1)
    time.sleep(5)  # the tools would follow right after the diamonds
    pickaxe, sword = amount(lab, BOT, "diamond_pickaxe"), amount(lab, BOT, "diamond_sword")
    stop(lab)
    time.sleep(1)
    reset(lab)
    return {"ok": diamonds == 3 and pickaxe == 1 and sword == 1, "chest": list(spot) if spot else None,
            "diamonds": diamonds, "pickaxe_in_bag": pickaxe, "sword_in_bag": sword, "seconds": seconds}


KEEP = {"Einzige Hacke bleibt im Gepaeck": only_tools}
