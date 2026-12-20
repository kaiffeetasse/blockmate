"""B2.7: Auf ein Pferd steigen auf Zuruf."""
from __future__ import annotations

import time

from talk import BOT, ask, prepare


def riding(lab) -> bool:
    data = lab.rc(f"data get entity {BOT} RootVehicle")[0]
    return 'id: "minecraft:horse"' in data


def horse(lab) -> dict:
    kai = prepare(lab)
    lab.rc("summon minecraft:horse 5 -60 5 {Tame:1b}")
    time.sleep(1)
    heard, start = len(kai.heard), time.time()
    accepted = ask(kai, "reite auf dem pferd", "On it")
    done = kai.wait_for("I am riding the horse", 60, heard)
    time.sleep(1)
    ok = riding(lab)
    return {"ok": accepted is not None and done and ok, "accepted": accepted,
            "done": done, "riding": ok, "seconds": round(time.time() - start, 1)}


SCENES = {"Pferd": horse}
