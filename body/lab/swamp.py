"""U7.15: im Freien stecken geblieben (run-40).

Er steht auf einer Mangrovenwurzel im Sumpf und braucht Stein. Der naechste liegt unter Wasser und Schlamm, dorthin gibt
es keinen Weg. In run-40 versuchte er einen Block nach dem anderen und stand 10 Minuten still. Er soll weggehen und den
Stein woanders holen. Der Server zaehlt.
"""
from __future__ import annotations

import time

from digup import layers, reset
from stuck import order, state
from talk import amount

BOT = "LabBot"
STONE = -53  # oberste Steinschicht
MUD = -50  # oberste Schlammschicht unter dem Wasser
SHORE = -48  # Wasserspiegel und Ufer
LAKE = 24
LIMIT = 300


def swamp(lab) -> dict:
    reset(lab)
    lab.rc(f"tp {BOT} 0.5 -20 0.5", *layers(-63, STONE, "stone"), *layers(STONE + 1, SHORE, "mud"),
           f"fill -{LAKE} {MUD + 1} -{LAKE} {LAKE} {SHORE} {LAKE} minecraft:water",
           f"fill 0 {MUD + 1} 0 0 {SHORE} 0 minecraft:mangrove_roots",
           f"tp {BOT} 0.5 {SHORE + 1} 0.5 0 0", f"give {BOT} minecraft:stone_pickaxe", f"give {BOT} minecraft:stick 3",
           f"give {BOT} minecraft:crafting_table", f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(2)
    deaths, start, far, made = lab.deaths(BOT), time.time(), 0.0, False
    mark = lab.mark()
    order(lab, "get stone_axe 1")
    while time.time() - start < LIMIT and not made and lab.deaths(BOT) == deaths:
        time.sleep(1)
        x, _, z = state(lab).get("pos") or [0, 0, 0]
        far = max(far, round((x * x + z * z) ** 0.5, 1))
        made = amount(lab, BOT, "stone_axe") > 0
    seconds, died = round(time.time() - start, 1), lab.deaths(BOT) > deaths
    left = any("geht woanders hin" in line for line in lab.lines(mark))
    reset(lab)
    return {"ok": made and not died, "made": made, "died": died, "far": far, "left": left, "seconds": seconds}


def leaves(lab) -> dict:
    """Mangrovenblaetter stehen im Wasser. Baritone hielt sie fuer Wasser und schwamm dagegen (Welt von run-40)."""
    reset(lab)
    leaf = "minecraft:mangrove_leaves[persistent=true,waterlogged=true]"
    lab.rc(f"tp {BOT} 0.5 -20 0.5", *layers(-63, SHORE, "stone"),
           f"fill -8 {MUD + 1} -8 8 {SHORE} 8 minecraft:water",
           *(f"fill -{r} {SHORE} -{r} {r} {SHORE} {r} {leaf if r % 2 else 'minecraft:water'}" for r in range(7, -1, -1)),
           f"setblock 0 {MUD + 1} 0 minecraft:mud",
           f"tp {BOT} 0.5 {SHORE} 0.5 0 0", f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(2)
    placed = "passed" in lab.rc(f"execute if block 1 {SHORE} 0 {leaf}")[0]
    deaths, start, out = lab.deaths(BOT), time.time(), False
    order(lab, f"goto 12 {SHORE + 1} 0")
    while time.time() - start < 60 and not out and lab.deaths(BOT) == deaths:
        time.sleep(0.5)
        out = (state(lab).get("pos") or [0])[0] > 10
    seconds, died = round(time.time() - start, 1), lab.deaths(BOT) > deaths
    reset(lab)
    return {"ok": placed and out and not died, "placed": placed, "out": out, "died": died, "seconds": seconds}


SCENES = {"Stein nur unter Wasser": swamp, "Blaetter im Wasser": leaves}
