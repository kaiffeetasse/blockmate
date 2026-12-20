"""B2.6: In ein Boot steigen auf Zuruf."""
from __future__ import annotations

import time

from talk import BOT, ask, prepare


def riding(lab) -> bool:
    data = lab.rc(f"data get entity {BOT} RootVehicle")[0]
    return 'id: "minecraft:boat"' in data


def boat(lab) -> dict:
    kai = prepare(lab)
    lab.rc("summon minecraft:boat 5 -60 5")
    time.sleep(1)
    heard, start = len(kai.heard), time.time()
    accepted = ask(kai, "steig ins boot", "On it")
    done = kai.wait_for("I am in the boat", 60, heard)
    time.sleep(1)
    ok = riding(lab)
    return {"ok": accepted is not None and done and ok, "accepted": accepted,
            "done": done, "riding": ok, "seconds": round(time.time() - start, 1)}


SCENES = {"Boot": boat}
