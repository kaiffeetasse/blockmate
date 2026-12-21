"""B4.2: 64 Holz liefern und nachpflanzen. Ein Birkenwald, Kai will 64 Holz. Am Ende hat Kai das Holz,
und wo ein Baum gefaellt ist, steht ein Setzling."""
from __future__ import annotations

import time

from talk import BOT, KAI, amount, ask, prepare

WOOD = 64
LIMIT = 900  # Sekunden: faellen, Setzlinge aus dem Laub holen, pflanzen, bringen
TREES = [(x, z) for z in (8, 13, 18) for x in range(-16, 17, 4)]


def is_log(lab, x: int, z: int) -> bool:
    return "passed" in lab.rc(f"execute if block {x} -60 {z} minecraft:birch_log")[0]


def is_sapling(lab, x: int, z: int) -> bool:
    return "passed" in lab.rc(f"execute if block {x} -60 {z} minecraft:birch_sapling")[0]


def clear(lab) -> None:
    lab.rc("fill -20 -60 -20 20 -50 20 minecraft:air", "fill -20 -49 -20 20 -35 20 minecraft:air", "kill @e[type=item]")


def wood(lab) -> dict:
    kai = prepare(lab)
    clear(lab)
    lab.rc(f"give {BOT} minecraft:iron_axe")
    for x, z in TREES:
        lab.rc(f"place feature minecraft:birch {x} -60 {z}")
    stumps = [(x, z) for x, z in TREES if is_log(lab, x, z)]
    try:
        heard, start = len(kai.heard), time.time()
        accepted = ask(kai, "hol mir 64 Holz", "replant trees")
        done = kai.wait_for("Completed", LIMIT, heard)
        seconds = round(time.time() - start, 1)
        time.sleep(3)  # Geworfenes laesst sich erst nach 2 Sekunden aufheben
        got = amount(lab, KAI, "birch_log")
        cut = [spot for spot in stumps if not is_log(lab, *spot)]
        bare = [spot for spot in cut if not is_sapling(lab, *spot)]
    finally:
        clear(lab)  # die anderen Lagen raeumen nur bis Hoehe -55 ab, Baumkronen reichen hoeher
    return {"ok": accepted is not None and done and got >= WOOD and len(cut) > 0 and not bare,
            "accepted": accepted, "done": done, "kai_has": got, "trees": len(stumps), "cut": len(cut),
            "bare": bare, "seconds": seconds}


def whole(lab) -> dict:
    """B4.4, Regel 20.12.2026: wer 5 Holz will, bekommt mehr. Ein angefangener Baum wird ganz gefaellt."""
    kai = prepare(lab)
    clear(lab)
    lab.rc(f"give {BOT} minecraft:iron_axe")
    spots = [(-4, 8), (0, 12), (4, 8)]
    for x, z in spots:
        lab.rc(f"place feature minecraft:birch {x} -60 {z}")
    spots = [spot for spot in spots if is_log(lab, *spot)]
    try:
        heard, start = len(kai.heard), time.time()
        accepted = ask(kai, "hol mir 5 Holz", "replant trees")
        done = kai.wait_for("Completed", LIMIT, heard)
        seconds = round(time.time() - start, 1)
        cut = [spot for spot in spots if not is_log(lab, *spot)]
        hanging = [(x, y, z) for x, z in cut for y in range(-59, -50)
                   if "passed" in lab.rc(f"execute if block {x} {y} {z} minecraft:birch_log")[0]]
        bare = [spot for spot in cut if not is_sapling(lab, *spot)]
    finally:
        clear(lab)
    return {"ok": accepted is not None and done and len(cut) > 0 and not hanging and not bare, "accepted": accepted,
            "done": done, "trees": len(spots), "cut": len(cut), "hanging": hanging, "bare": bare, "seconds": seconds}


def column(lab, spots) -> list[int]:
    """Stamm-Bloecke je Baum. Birken wachsen gerade, die Saeule ueber dem Stumpf reicht."""
    commands = [f"execute if block {x} {y} {z} minecraft:birch_log" for x, z in spots for y in range(-60, -49)]
    answers = lab.rc(*commands)
    return [sum("passed" in answer for answer in answers[i * 11:(i + 1) * 11]) for i in range(len(spots))]


def one_by_one(lab) -> dict:
    """B4.5, Regel 21.12.2026: einen Baum nach dem anderen. Nie zwei Baeume gleichzeitig angefangen."""
    kai = prepare(lab)
    clear(lab)
    lab.rc(f"give {BOT} minecraft:iron_axe")
    spots = [(-4, 8), (0, 12), (4, 8)]
    for x, z in spots:
        lab.rc(f"place feature minecraft:birch {x} -60 {z}")
    spots = [spot for spot in spots if is_log(lab, *spot)]
    full = column(lab, spots)
    try:
        heard, start = len(kai.heard), time.time()
        accepted = ask(kai, "hol mir 12 Holz", "replant trees")
        done, both, most = False, None, 0
        while time.time() - start < LIMIT:
            counts = column(lab, spots)
            started = [spot for spot, n, m in zip(spots, counts, full) if 0 < n < m]
            most = max(most, len(started))
            if len(started) > 1 and both is None:
                both = {"seconds": round(time.time() - start, 1), "trees": started, "logs": counts}
            if any("Completed" in line for line in kai.heard[heard:]):
                done = True
                break
            time.sleep(0.5)
        seconds = round(time.time() - start, 1)
        cut = [spot for spot in spots if not is_log(lab, *spot)]
    finally:
        clear(lab)
    return {"ok": accepted is not None and done and len(cut) >= 2 and both is None, "accepted": accepted,
            "done": done, "trees": len(spots), "cut": len(cut), "full": full, "two_started": both,
            "seconds": seconds}


SCENES = {"Birkenwald": wood}
WHOLE = {"Ganzer Baum": whole}
ONE_BY_ONE = {"Einer nach dem anderen": one_by_one}
