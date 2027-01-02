"""U7.18: eine Truhe mit einem Block darauf geht nicht auf. In run-46 versuchte er es 18 Minuten lang."""
from __future__ import annotations

import itertools
import time

from portal import BOT, send

Y = 100  # Truhen unter y 50 laesst er liegen
LIMIT = 45
PLACES = itertools.count(0, 40)  # jede Runde woanders: eine geoeffnete Truhe merkt er sich


def loot(top: tuple[str, ...]):
    def play(lab) -> dict:
        x = next(PLACES)
        send(lab, "@stop")
        lab.rc(f"tp {BOT} {x}.5 -60 0.5")
        time.sleep(2)  # erst muss die Gegend geladen sein
        lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", f"clear {BOT}", f"effect clear {BOT}",
               f"fill {x - 12} {Y} -12 {x + 12} {Y + 6} 12 minecraft:air",
               f"fill {x - 12} {Y - 1} -12 {x + 12} {Y - 1} 12 minecraft:stone",
               f"tp {BOT} {x}.5 {Y} 0.5 -90 0", f"give {BOT} minecraft:stone_pickaxe",
               f'setblock {x + 3} {Y} 0 minecraft:chest{{Items:[{{Slot:4b,id:"minecraft:golden_apple",count:1}}]}}',
               *(f"setblock {x + 3} {Y + 1 + i} 0 minecraft:{block}" for i, block in enumerate(top)))
        time.sleep(3)  # der Blockscanner muss die Truhe kennen
        start, got = time.time(), False
        send(lab, "@gamer")
        while time.time() - start < LIMIT and not got:
            time.sleep(0.5)
            got = "golden_apple" in lab.rc(f"data get entity {BOT} Inventory")[0]
        seconds = round(time.time() - start, 1)
        send(lab, "@stop")
        lab.rc(f"tp {BOT} {x}.5 -60 0.5", f"fill {x - 12} {Y - 1} -12 {x + 12} {Y + 6} 12 minecraft:air", f"clear {BOT}")
        return {"ok": got, "seconds": seconds}
    return play


SCENES = {"Truhe mit Erde darauf": loot(("dirt", "dirt")), "Truhe frei": loot(())}
