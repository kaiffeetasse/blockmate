"""U10.2: Drei Creeper nacheinander, keiner darf explodieren.

Ohne Abstandsregel laeuft der Bot auf den Creeper zu und schlaegt zu, bis der zuendet: eine
Explosion toetet ihn ohne Ruestung und reisst Loecher in den Boden. Richtig ist: aus Reichweite
schlagen, sobald die Zuendschnur brennt (Rauch) oder keine Waffe da ist, Abstand holen, dann wieder
ran. Beweis am Server: alle drei Creeper tot, volles Leben und der Boden ringsum unversehrt.
"""
from __future__ import annotations

import re
import time

from stuck import order, stop

BOT = "LabBot"
GROUND = -60
SIZE = 20          # halbe Kantenlaenge des Bodens, auf dem Explosionen Loecher hinterlassen
TIMEOUT = 45       # je Creeper
COUNT = 3


def reset(lab) -> None:
    stop(lab)
    lab.rc("difficulty peaceful", "kill @e[type=!player]", "time set day", "gamerule doDaylightCycle false",
           f"fill {-SIZE} -61 {-SIZE} {SIZE} -61 {SIZE} minecraft:grass_block",
           f"fill {-SIZE} -60 {-SIZE} {SIZE} -54 {SIZE} minecraft:air",
           f"clear {BOT}", f"effect clear {BOT}", f"tp {BOT} 0.5 {GROUND} 0.5 0 0")
    time.sleep(1)


def creepers(lab) -> int:
    answer = lab.rc("execute if entity @e[type=minecraft:creeper]")[0]
    match = re.search(r"[Cc]ount: (\d+)", answer)
    return int(match[1]) if match else 0


def ground_left(lab) -> int:
    """Zaehlt die Bodenbloecke: jede Explosion reisst welche heraus."""
    answer = lab.rc(
        f"fill {-SIZE} -61 {-SIZE} {SIZE} -61 {SIZE} minecraft:air replace minecraft:grass_block")[0]
    match = re.search(r"filled (\d+)", answer.lower())
    return int(match[1]) if match else -1


def three_in_a_row(lab) -> dict:
    reset(lab)
    total = (2 * SIZE + 1) ** 2
    lab.rc(f"give {BOT} minecraft:diamond_sword 1", f"give {BOT} minecraft:cooked_beef 16",
           "gamerule naturalRegeneration false", "difficulty easy")
    deaths, start = lab.deaths(BOT), time.time()
    health, killed = 20.0, 0
    for number in range(COUNT):
        lab.rc(f"summon minecraft:creeper 8 {GROUND} 0 {{PersistenceRequired:1b}}")
        order(lab, "kill creeper 1")
        deadline = time.time() + TIMEOUT
        while time.time() < deadline:
            time.sleep(0.25)
            health = min(health, lab.number(BOT, "Health"))
            if lab.deaths(BOT) > deaths:
                break
            if creepers(lab) == 0:
                killed += 1
                break
        if lab.deaths(BOT) > deaths:
            break
    time.sleep(1)
    health = min(health, lab.number(BOT, "Health"))
    left = creepers(lab)
    ground = ground_left(lab)
    died = lab.deaths(BOT) > deaths
    seconds = round(time.time() - start, 1)
    stop(lab)
    reset(lab)
    return {"ok": killed == COUNT and left == 0 and not died and ground == total and health >= 20.0,
            "killed": killed, "left": left, "died": died, "health": health,
            "ground": ground, "of": total, "seconds": seconds}


SCENES = {"drei Creeper": three_in_a_row}
