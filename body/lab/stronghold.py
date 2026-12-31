"""E8.2: Von der Oberflaeche zur Festung graben und die Portal-Kammer finden.

Die Festung ist ein Steinberg ueber der flachen Testwelt; die Portal-Kammer mit zwoelf
Endportal-Rahmen liegt zehn Bloecke unter der Oberflaeche. Der Bot kennt die Stelle (wie nach
zwei Wuerfen, E8.1) und muss sich durch den Stein zur Kammer graben.
"""
from __future__ import annotations

import re
import time

from stuck import stop

BOT = "LabBot"
X, Z = 200, 0             # Mitte der Festung
FLOOR = -10               # Boden der Portal-Kammer, darauf die Rahmen
START = 60                # so weit weg startet er
SECONDS = 120
FRAMES = [(x, Z - 2) for x in (X - 1, X, X + 1)] + [(x, Z + 2) for x in (X - 1, X, X + 1)] \
    + [(X - 2, z) for z in (Z - 1, Z, Z + 1)] + [(X + 2, z) for z in (Z - 1, Z, Z + 1)]


def send(lab, command: str) -> None:
    (lab.client / "altoclef/command.txt").write_text(command)


def pos(lab) -> list[float]:
    answer = lab.rc(f"data get entity {BOT} Pos")[0]
    return [float(n) for n in re.findall(r"(-?[\d.]+)d", answer)]


def facing(x: int, z: int) -> str:
    """E8.3: Alle 12 Rahmen muessen nach innen sehen, sonst bleibt der Ring mit 12 Augen inaktiv."""
    if abs(z - Z) == 2:
        return "south" if z < Z else "north"
    return "east" if x < X else "west"


def build(lab) -> list[str]:
    slabs = [f"fill 50 {low} -8 215 {low + 8} 8 minecraft:stone" for low in range(-60, -7, 9)]
    return lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
                  "forceload add 190 -16 215 16",
                  *slabs, "fill 50 -6 -8 215 -1 8 minecraft:stone",
                  f"fill {X - 5} {FLOOR} {Z - 5} {X + 5} {FLOOR} {Z + 5} minecraft:stone_bricks",
                  f"fill {X - 5} {FLOOR + 1} {Z - 5} {X + 5} {FLOOR + 5} {Z + 5} minecraft:air",
                  *(f"setblock {x} {FLOOR} {z} minecraft:end_portal_frame[facing={facing(x, z)}]" for x, z in FRAMES),
                  f"clear {BOT}", f"tp {BOT} {START + 0.5} 0 0.5 0 0",
                  f"give {BOT} minecraft:diamond_pickaxe", f"give {BOT} minecraft:cooked_beef 16")


def frame_count(lab) -> int:
    return sum("passed" in lab.rc(f"execute if block {x} {FLOOR} {z} minecraft:end_portal_frame")[0]
               for x, z in FRAMES)


def inside(at: list[float]) -> bool:
    return X - 5 <= at[0] < X + 6 and Z - 5 <= at[2] < Z + 6 and FLOOR - 0.5 < at[1] <= FLOOR + 6


def dig(lab) -> dict:
    stop(lab)
    build(lab)
    time.sleep(1)
    before = frame_count(lab)
    deaths, start = lab.deaths(BOT), time.time()
    send(lab, f"festung {X} {Z}")
    at = pos(lab)
    while time.time() - start < SECONDS:
        time.sleep(1)
        at = pos(lab)
        if inside(at) or lab.deaths(BOT) > deaths:
            break
    frames, died = frame_count(lab), lab.deaths(BOT) > deaths
    stop(lab)
    return {"ok": inside(at) and before == len(FRAMES) and frames == len(FRAMES) and not died,
            "inside": inside(at), "at": [round(n, 1) for n in at], "frames": frames, "died": died,
            "seconds": round(time.time() - start, 1)}


def dim(lab) -> str:
    answer = lab.rc(f"data get entity {BOT} Dimension")[0]
    return answer.rsplit(":", 1)[-1].strip('" \n')


def eyed(lab) -> int:
    return sum("passed" in lab.rc(f"execute if block {x} {FLOOR} {z} minecraft:end_portal_frame[eye=true]")[0]
               for x, z in FRAMES)


def enter(lab) -> dict:
    """E8.3: in der Portal-Kammer mit zwoelf Augen alle Rahmen fuellen und durch das Portal gehen."""
    stop(lab)
    build(lab)
    lab.rc(f"fill {X - 1} {FLOOR} {Z - 1} {X + 1} {FLOOR} {Z + 1} minecraft:air",
           f"clear {BOT}", f"give {BOT} minecraft:ender_eye {len(FRAMES)}",
           f"tp {BOT} {X + 0.5} {FLOOR} {Z + 0.5} 0 0")
    time.sleep(1)
    before = eyed(lab)
    deaths, start = lab.deaths(BOT), time.time()
    send(lab, "endportal")
    where = dim(lab)
    while time.time() - start < SECONDS:
        time.sleep(1)
        where = dim(lab)
        if where == "the_end" or lab.deaths(BOT) > deaths:
            break
    eyes, portal = eyed(lab), "passed" in lab.rc(f"execute if block {X} {FLOOR} {Z} minecraft:end_portal")[0]
    died = lab.deaths(BOT) > deaths
    stop(lab)
    return {"ok": where == "the_end" and portal and eyes == len(FRAMES) and before == 0 and not died,
            "dim": where, "eyes": eyes, "portal": portal, "before": before, "died": died,
            "seconds": round(time.time() - start, 1)}


SCENES = {"Steinberg": dig}
ENTER = {"Endportal": enter}
