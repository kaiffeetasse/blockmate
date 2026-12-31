"""U7.14: tief im Fels, keine Spitzhacke (run-39).

Der naechste Baum steht oben. Stein von Hand ist so teuer, dass die Wegsuche nach 2 s ohne Weg endet: in run-39 stand
er die letzten 24 Minuten still. Er soll sich von Hand nach oben graben und die Hacke bauen. Der Server zaehlt.
"""
from __future__ import annotations

import time

from stuck import order, state, stop
from talk import amount

BOT = "LabBot"
GROUND = -60
TOP = -36  # oberste Steinschicht
WIDE = 30
TREE = 14
CAVE = 28  # breite Hoehle: jede Stelle ist ein moeglicher Aufstieg. Ohne sie schafft ein freier Rechner die Suche in 2 s


def layers(low: int, high: int, block: str) -> list[str]:
    """Hoechstens 32768 Bloecke je fill."""
    return [f"fill -{WIDE} {y} -{WIDE} {WIDE} {min(y + 7, high)} {WIDE} minecraft:{block}" for y in range(low, high + 1, 8)]


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "time set day", f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 -20 0.5",
           *layers(GROUND, -29, "air"), *layers(-63, -62, "dirt"), *layers(-61, -61, "grass_block"),
           "kill @e[type=!player]", f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def buried(lab, *extra: str) -> dict:
    reset(lab)
    lab.rc(f"tp {BOT} 0.5 -20 0.5", *layers(-63, TOP, "stone"),
           f"fill {TREE} {TOP + 1} 0 {TREE} {TOP + 5} 0 minecraft:oak_log",
           f"fill -{CAVE} {GROUND} -{CAVE} {CAVE} {GROUND + 1} {CAVE} minecraft:air", *extra,
           f"tp {BOT} 0.5 {GROUND} 0.5 0 0", f"give {BOT} minecraft:cobblestone 64",
           f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(2)
    deaths, start, highest, made = lab.deaths(BOT), time.time(), GROUND, False
    mark = lab.mark()
    order(lab, "get wooden_pickaxe 1")
    while time.time() - start < 420 and not made and lab.deaths(BOT) == deaths:
        time.sleep(1)
        highest = max(highest, round((state(lab).get("pos") or [0, GROUND, 0])[1], 1))
        made = amount(lab, BOT, "wooden_pickaxe") > 0
    seconds, died = round(time.time() - start, 1), lab.deaths(BOT) > deaths
    dug = any("graebt sich von Hand hoch" in line for line in lab.lines(mark))
    health = lab.number(BOT, "Health")
    reset(lab)
    return {"ok": made and not died, "made": made, "died": died, "health": round(health, 1), "highest": highest, "dug": dug,
            "seconds": seconds}


def lava(lab) -> dict:
    """Lava ueber dem Start und unter dem Baum, wohin er zuerst laeuft: er muss zur Seite ausweichen."""
    return buried(lab, "fill 0 -54 0 0 -53 0 minecraft:lava", f"fill {TREE} -54 0 {TREE} -53 0 minecraft:lava")


DIG_UP = {"Baum oben, keine Hacke": buried, "Lava ueber ihm": lava}
