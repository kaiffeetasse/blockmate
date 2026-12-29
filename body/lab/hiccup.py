"""U7.10: Ein goto ist erst fertig, wenn auch der Server ihn am Ziel sieht.

Haengt der Server, laeuft der Client allein weiter (auch durch Bloecke, die nur er abgebaut hat) und
sieht sich am Ziel; danach setzt der Server ihn zurueck. Das Labor haelt seinen eigenen Server dafuer
6 s an (SIGSTOP/SIGCONT auf dessen Prozessgruppe). RCON antwortet dann nicht, gefragt wird nur der
Koerper (/zustand, laeuft im Client).
ok: beim Anhalten lief der Auftrag, der Client erreichte waehrend des Haengens das Ziel (sonst zeigt
die Szene nichts), "fertig" wurde dabei nicht gemeldet, und danach wird es gemeldet, waehrend er auch
auf dem Server am Ziel steht.
"""
from __future__ import annotations

import math
import os
import signal
import time

from stuck import order, state, stop

BOT = "LabBot"
GROUND = -60
TARGET = [12, GROUND, 0]
FREEZE = 6.0
LIMIT = 40


def at_target(pos) -> bool:
    return [math.floor(v) for v in pos] == TARGET


def walk(lab, wall: bool) -> dict:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -16 -61 -16 16 -61 16 minecraft:grass_block",
           "fill -16 -60 -16 16 -50 16 minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"give {BOT} minecraft:cooked_beef 16",
           f"tp {BOT} 0.5 {GROUND} 0.5 -90 0")
    if wall:  # quer durch das ganze Feld, 4 hoch: er muss hindurchgraben
        lab.rc(f"fill 6 {GROUND} -16 6 {GROUND + 3} 16 minecraft:dirt")
    time.sleep(1)
    order(lab, f"goto {TARGET[0]} {TARGET[1]} {TARGET[2]}")
    start = time.time()
    s = state(lab)
    while s["pos"][0] < 1.5 and time.time() - start < 10:
        time.sleep(0.05)
        s = state(lab)
    running = s["auftrag"]["status"] == "laeuft" and not at_target(s["pos"])
    reached, early, server = False, False, lab.started[0].pid  # eigene Sitzung: pid == Prozessgruppe
    try:
        os.killpg(server, signal.SIGSTOP)
        end = time.time() + FREEZE
        while time.time() < end:
            s = state(lab)
            reached = reached or at_target(s["pos"])
            early = early or s["auftrag"]["status"] == "fertig"
            time.sleep(0.2)
    finally:
        os.killpg(server, signal.SIGCONT)
    thawed = time.time()
    done, pos = False, [0.0, 0.0, 0.0]
    while time.time() - thawed < LIMIT:
        if state(lab)["auftrag"]["status"] == "fertig":
            pos = [lab.number(BOT, f"Pos[{i}]") for i in range(3)]
            done = True
            break
        time.sleep(0.2)
    seconds = round(time.time() - thawed, 1)
    stop(lab)
    return {"ok": running and reached and not early and done and at_target(pos), "running": running,
            "reached": reached, "early": early, "done": done, "server_pos": [round(v, 1) for v in pos],
            "seconds": seconds}


SCENES = {
    "Freier Weg": lambda lab: walk(lab, False),
    "Erdwand": lambda lab: walk(lab, True),
}
