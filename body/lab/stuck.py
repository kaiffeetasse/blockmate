"""U7.2: eingemauert starten und wieder herauskommen.

Der Bot steht in einem geschlossenen Glaskasten (fremde Bauart, BuildGuard: nicht abbaubar).
Der Auftrag "goto" fuehrt nicht hinaus. Nach 60 s ohne Fortschritt muss der Koerper einen
anderen Weg versuchen (U7.1: Stuck.OTHER_PATH) und sich befreien.
"""
from __future__ import annotations

import json
import math
import time
import urllib.request

from world import API_PORT, LabError

BOT = "LabBot"
GROUND = -60
TARGET = (8, GROUND, 0)
TIMEOUT = 150


def order(lab, command: str) -> None:
    request = urllib.request.Request(f"http://127.0.0.1:{API_PORT}/auftrag", method="POST",
                                     data=json.dumps({"id": f"stuck-{int(time.time())}", "befehl": command}).encode(),
                                     headers={"X-Blockmate-Token": lab.api_token, "Content-Type": "application/json"})
    with urllib.request.urlopen(request, timeout=10) as answer:
        if answer.status != 200:
            raise LabError(f"Auftrag abgelehnt: {answer.status}")


def stop(lab) -> None:
    request = urllib.request.Request(f"http://127.0.0.1:{API_PORT}/stopp", method="POST", data=b"{}",
                                     headers={"X-Blockmate-Token": lab.api_token, "Content-Type": "application/json"})
    try:
        urllib.request.urlopen(request, timeout=10).read()
    except Exception:  # noqa: BLE001
        pass


def state(lab) -> dict:
    request = urllib.request.Request(f"http://127.0.0.1:{API_PORT}/zustand",
                                     headers={"X-Blockmate-Token": lab.api_token})
    with urllib.request.urlopen(request, timeout=10) as answer:
        return json.load(answer)


def prepare(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           "fill -12 -61 -12 12 -61 12 minecraft:grass_block",
           "fill -12 -60 -12 12 -52 12 minecraft:air",
           f"clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    # Geschlossener Glaskasten (BuildGuard schuetzt fremde Bauart vor dem Abbau).
    lab.rc("fill -1 -60 -1 1 -58 1 minecraft:glass",
           "fill 0 -60 0 0 -59 0 minecraft:air",
           f"tp {BOT} 0.5 {GROUND} 0.5 0 0",
           f"give {BOT} minecraft:cooked_beef 16")
    time.sleep(1)


def walled_in(lab) -> dict:
    prepare(lab)
    box = lab.rc(f"execute if block 1 {GROUND} 0 minecraft:glass", f"execute if block -1 {GROUND} 0 minecraft:glass",
                 f"execute if block 0 {GROUND} 1 minecraft:glass", f"execute if block 0 {GROUND} -1 minecraft:glass",
                 f"execute if block 0 {GROUND + 2} 0 minecraft:glass")[0]
    closed = "passed" in box
    deaths, start = lab.deaths(BOT), time.time()
    order(lab, f"goto {TARGET[0]} {TARGET[1]} {TARGET[2]}")
    out, pos, seconds = False, [0.5, GROUND, 0.5], 0.0
    while time.time() - start < TIMEOUT:
        time.sleep(0.5)
        s = state(lab)
        pos = s.get("pos") or pos
        if math.floor(pos[0]) != 0 or math.floor(pos[2]) != 0:
            out = True
            seconds = round(time.time() - start, 1)
            break
        if lab.deaths(BOT) > deaths:
            break
    died = lab.deaths(BOT) > deaths
    seconds = seconds or round(time.time() - start, 1)
    stop(lab)
    return {"ok": closed and out and not died, "closed": closed, "out": out, "died": died,
            "seconds": seconds, "pos": pos}


SCENES = {"Eingemauert": walled_in}
