"""U5.3: ohne laufenden Auftrag gestorben: von selbst wieder aufstehen."""
from __future__ import annotations

import time

from portal import BOT, send

TIMEOUT = 15


def die_idle(lab) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "gamerule doImmediateRespawn false",
           f"tp {BOT} 0 -60 0 0 0")
    time.sleep(1)
    deaths = lab.deaths(BOT)
    lab.rc(f"kill {BOT}")
    start, died, alive = time.time(), False, False
    while time.time() - start < TIMEOUT and not alive:
        time.sleep(0.3)
        died = died or lab.deaths(BOT) > deaths
        alive = died and lab.number(BOT, "Health") > 0
    seconds = round(time.time() - start, 1)
    return {"ok": died and alive, "died": died, "alive": alive, "seconds": seconds}


SCENES = {"ohne Auftrag gestorben": die_idle}
