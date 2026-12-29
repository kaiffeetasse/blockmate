"""U7.11: Nach der Ankunft im Nether fehlt der Boden vor und hinter dem Portal; er setzt ihn von innen und geht weiter.

Run 33 (10 Minuten Stillstand): wer im Portal steht, soll laut PlaceBlockTask erst schleichend hinaus, und
schleichend kommt keiner ueber die Kante, die genau der fehlende Boden ist.
Er laeuft selbst ("@goto NETHER") durch ein Portal in der Oberwelt (echte Abklingzeit); das Gegenportal im Nether steht frei,
3 Bloecke ueber sicherem Boden. Dann "@gamer" wie im Lauf: BeatMinecraftTask startet SafeNetherPortalTask.
Zeitlimit 30 s: vier Klicks brauchen unter 5 s, und der Ausweg der WorldSurvivalChain (ab 5 s im Portal,
alle 5 s neue Blickrichtung) hat darin mehrere Versuche.
"""
from __future__ import annotations

import time

from portal import NETHER, send, where

BOT = "LabBot"
LIMIT = 30
FLOOR = [(x, 68, z) for x in (0, 1) for z in (-1, 1)]   # unter dem Portal, davor und dahinter


def is_(lab, condition: str) -> bool:
    return "passed" in lab.rc(f"execute {condition}")[0]


def clean(lab) -> None:
    send(lab, "@stop")
    lab.rc(f"execute in minecraft:overworld run tp {BOT} 8.5 -60 8.5", "fill -1 -60 0 2 -57 0 minecraft:air",
           "fill -1 -61 0 2 -61 0 minecraft:grass_block", f"{NETHER}fill -12 66 -12 12 80 12 minecraft:air",
           f"clear {BOT}", "kill @e[type=item]", f"{NETHER}kill @e[type=item]")


def arrive(lab) -> dict:
    lab.rc(f"{NETHER}forceload add -32 -32 32 32")
    lab.wait(lambda: is_(lab, "in minecraft:the_nether if loaded -32 64 -32 if loaded 32 64 32"), 60,
             "Nether laedt nicht")
    clean(lab)
    lab.rc("difficulty easy", "kill @e[type=!player]", "time set day",
           f"{NETHER}fill -14 60 -14 14 84 14 minecraft:netherrack",
           f"{NETHER}fill -12 66 -12 12 80 12 minecraft:air",
           f"{NETHER}fill -1 68 0 2 72 0 minecraft:obsidian",
           f"{NETHER}fill 0 69 0 1 71 0 minecraft:nether_portal[axis=x]",
           "fill -1 -61 0 2 -57 0 minecraft:obsidian",
           "fill 0 -60 0 1 -58 0 minecraft:nether_portal[axis=x]",
           f"give {BOT} minecraft:cobblestone 32", f"give {BOT} minecraft:diamond_pickaxe",
           f"give {BOT} minecraft:cooked_beef 16")
    lab.wait(lambda: lab.number(BOT, "PortalCooldown") == 0, 30, "Portal-Abklingzeit bleibt")
    open_floor = all(is_(lab, f"in minecraft:the_nether if block {x} {y} {z} minecraft:air") for x, y, z in FLOOR)
    deaths = lab.deaths(BOT)
    lab.rc(f"tp {BOT} 0.5 -60 3.5 180 0")
    send(lab, "@goto NETHER")   # laeuft selbst hinein; so zaehlt die Portal-Stuck-Uhr erst ab der Ankunft
    lab.wait(lambda: where(lab)[0] == "the_nether", 30, "Bot kommt nicht durchs Portal")
    send(lab, "@gamer")
    start, filled, outside = time.time(), False, False
    while time.time() - start < LIMIT and not (filled and outside) and lab.deaths(BOT) == deaths:
        time.sleep(0.5)
        filled = all(is_(lab, f"in minecraft:the_nether if block {x} {y} {z} minecraft:cobblestone")
                     for x, y, z in FLOOR)
        outside = not is_(lab, f"at {BOT} if block ~ ~ ~ minecraft:nether_portal")
    seconds = round(time.time() - start, 1)
    dim, pos = where(lab)
    died = lab.deaths(BOT) > deaths
    clean(lab)
    return {"ok": open_floor and filled and outside and not died and dim == "the_nether", "open_floor": open_floor,
            "filled": filled, "outside": outside, "died": died, "pos": [round(v, 1) for v in pos], "seconds": seconds}


SCENES = {"kein Boden am Portal": arrive}
