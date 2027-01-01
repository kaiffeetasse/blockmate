"""E1.4: "fäll einen baum" fällt sofort einen Baum, ohne nach der Menge zu fragen."""
from __future__ import annotations

import time

from talk import BOT, amount, ask, prepare

TREE = ("fill 6 -60 -6 6 -57 -4 minecraft:oak_log",)


def chop(sentence: str):
    def run(lab) -> dict:
        kai = prepare(lab)
        lab.rc(*TREE)
        time.sleep(1)
        start = time.time()
        accepted = ask(kai, sentence, "On it")
        logs = 0
        while time.time() - start < 60:
            logs = amount(lab, BOT, "oak_log")
            if logs >= 3:
                break
            time.sleep(0.5)
        return {"ok": accepted is not None and logs >= 3, "accepted": accepted, "logs": logs,
                "seconds": round(time.time() - start, 1)}
    return run


SCENES = {"Deutsch": chop("fäll einen baum"), "Englisch": chop("chop down a tree")}


# B4.3: Sapling auf Zuruf in einen freien Platz setzen.
import json
import urllib.request
from world import API_PORT


def _gestellt(lab) -> tuple[int, int, int] | None:
    request = urllib.request.Request(f"http://127.0.0.1:{API_PORT}/zustand",
                                     headers={"X-Blockmate-Token": lab.api_token})
    with urllib.request.urlopen(request, timeout=10) as answer:
        state = json.load(answer)
    placed = state.get("gestellt")
    return tuple(placed["pos"]) if placed and placed.get("block") == "oak_sapling" else None


def plant(sentence: str):
    def run(lab) -> dict:
        kai = prepare(lab)
        lab.rc(f"give {BOT} minecraft:oak_sapling 1")
        time.sleep(1)
        heard, start = len(kai.heard), time.time()
        accepted = ask(kai, sentence, "On it")
        done = kai.wait_for("Completed", 60, heard)
        pos = _gestellt(lab)
        there = bool(pos) and "passed" in lab.rc(
            f"execute if block {pos[0]} {pos[1]} {pos[2]} minecraft:oak_sapling")[0]
        left = amount(lab, BOT, "oak_sapling")
        return {"ok": accepted is not None and done and there and left == 0,
                "accepted": accepted, "done": done, "pos": pos, "sapling": there, "left": left,
                "seconds": round(time.time() - start, 1)}
    return run


PLANT = {"Deutsch": plant("pflanz einen baum"), "Englisch": plant("plant a tree")}


def fell(lab) -> dict:
    """E1.2: fällt einen ganzen Baum, oben bleibt kein Stammblock in der Luft haengen."""
    kai = prepare(lab)
    lab.rc("fill -20 -60 -20 20 -48 20 minecraft:air")
    lab.rc("place feature minecraft:oak 4 -60 4")
    time.sleep(1)
    trunk = [y for y in range(-60, -46)
             if "passed" in lab.rc(f"execute if block 4 {y} 4 minecraft:oak_log")[0]]
    if not trunk:
        return {"ok": False, "reason": "kein Baum gewachsen"}
    start = time.time()
    accepted = ask(kai, "fäll einen baum", "On it")
    left = trunk
    while time.time() - start < 120:
        left = [y for y in trunk if "passed" in lab.rc(f"execute if block 4 {y} 4 minecraft:oak_log")[0]]
        if not left:
            break
        time.sleep(1)
    time.sleep(2)
    got = amount(lab, BOT, "oak_log")
    return {"ok": accepted is not None and not left and got >= 3, "accepted": accepted,
            "trunk": len(trunk), "left": left, "logs": got, "seconds": round(time.time() - start, 1)}


FELL = {"Baum faellen": fell}
