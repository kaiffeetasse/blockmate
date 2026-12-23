"""E10.3: im Drachenatem sofort raus und draussen bleiben, solange die Wolke steht.
E10.4: den sitzenden Drachen treffen, ohne hochgeworfen zu werden.

Der Drachenatem ist eine AreaEffectCloud (wie ein Verweiltrank). Die Szene nimmt dieselbe Entitaet
ohne Gifttrank: gemessen wird, ob der Bot den Atem verlaesst und nicht wieder hineinlaeuft.
Fuer E10.4 landet ein Drache wie im End auf dem Brunnen (DragonPhase 3) und der Bot railt sich an
seinen Kopf. Der Drache wirft nur hoch, wenn er nicht getroffen wurde: ein Treffer schuetzt eine
Sekunde (hurtTime), ein Biss dauert 1,6 s.
"""
from __future__ import annotations

import math
import re
import time

from portal import BOT, send, where

TIMEOUT = 40
SAFE = 10          # so weit weg schickt ihn GoalRunAway
RADIUS = 3.0       # Radius der Wolke
CLOUD_TICKS = 240  # 12 Sekunden
SAMPLE = 0.4
DRAGON = "data get entity @e[type=minecraft:ender_dragon,limit=1]"
READY = 45         # so lange darf es dauern, bis der erste Treffer sitzt (Atemphasen dazwischen)
SETTLE = 3.0       # nach dem Treffer noch so lange auf Knockback achten
THROWN = 0.4       # so hoch darf er nicht springen (Knockback wirft mehrere Bloecke)
DAMAGE = 7         # ein Treffer mit dem Diamantschwert; mehr als ein halber Treffer zaehlt


def prepare(lab) -> None:
    send(lab, "@idle")  # @stop wuerde die TaskRunner ganz aussschalten, dann reagiert keine Kette mehr
    lab.rc("difficulty peaceful", "kill @e[type=!player]", f"clear {BOT}",
           "fill -40 -61 -40 40 -61 40 minecraft:grass_block",
           "fill -40 -60 -40 40 -55 40 minecraft:air",
           f"tp {BOT} 0 -60 0 0 0", f"effect clear {BOT}",
           f"effect give {BOT} minecraft:instant_health 1 10 true")
    time.sleep(1.5)


def judge(samples: list[tuple[float, float]], died: bool) -> dict:
    """Grün: einmal SAFE weg und danach nie wieder in die Wolke, waehrend sie steht."""
    distances = [math.hypot(x, z) for x, z in samples]
    escaped = any(d >= SAFE for d in distances)
    back = False
    if escaped:
        first = next(i for i, d in enumerate(distances) if d >= SAFE)
        back = any(d < RADIUS for d in distances[first:])
    return {"ok": escaped and not back and not died, "escaped": escaped, "back": back, "died": died,
            "max": round(max(distances), 1) if distances else 0.0}


def in_breath(lab) -> dict:
    prepare(lab)
    lab.rc("difficulty easy")  # sonst ist die Abwehrkette aus und nichts passiert
    time.sleep(0.5)
    deaths = lab.deaths(BOT)
    lab.rc(f"summon minecraft:area_effect_cloud 0 -59 0 {{Duration:{CLOUD_TICKS}, Radius:{RADIUS}f}}")
    start, samples, died = time.time(), [], False
    while time.time() - start < CLOUD_TICKS / 20.0 and not died:
        time.sleep(SAMPLE)
        died = lab.deaths(BOT) > deaths
        _, pos = where(lab)
        samples.append((pos[0], pos[2]))
    lab.rc("kill @e[type=minecraft:area_effect_cloud]")
    return {**judge(samples, died), "seconds": round(time.time() - start, 1)}


def dragon_hp(lab) -> float:
    answer = lab.rc(DRAGON)[0]
    found = re.search(r"Health: ([\d.]+)", answer)
    return float(found[1]) if found else -1.0


def dragon_phase(lab) -> int:
    answer = lab.rc(DRAGON)[0]
    found = re.search(r"DragonPhase: (-?\d+)", answer)
    return int(found[1]) if found else -1


def judge_hits(damage: float, lowest: float, highest: float, start_y: float, died: bool) -> dict:
    """Grün: er hat den Drachen getroffen, ward nicht hochgeworfen und hat keinen Drachenschaden genommen."""
    hit_it = damage >= DAMAGE
    thrown = highest - start_y > THROWN
    hurt = lowest < 19.5
    return {"ok": hit_it and not thrown and not hurt and not died, "hit": hit_it, "thrown": thrown, "hurt": hurt,
            "damage": round(damage, 1), "lowest": lowest, "highest": round(highest, 2), "died": died}


def sitting_dragon(lab) -> dict:
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=minecraft:ender_dragon]", "kill @e[type=!player]", f"clear {BOT}",
           "fill -30 -61 -30 30 -61 30 minecraft:stone", "fill -30 -60 -30 30 -45 30 minecraft:air",
           "setblock 0 -57 0 minecraft:bedrock",
           f"tp {BOT} 0 -60 4 0 0", f"effect clear {BOT}", f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"give {BOT} minecraft:diamond_sword", f"give {BOT} minecraft:cooked_beef 8",
           *(f"item replace entity {BOT} armor.{slot} with minecraft:{item}" for slot, item in
             (("head", "diamond_helmet"), ("chest", "diamond_chestplate"), ("legs", "diamond_leggings"),
              ("feet", "diamond_boots"))))
    time.sleep(1)
    lab.rc("summon minecraft:ender_dragon 0 -40 0 {DragonPhase:3}")
    lab.wait(lambda: dragon_phase(lab) in (5, 6, 7), 25, "Drache sitzt nicht")
    lab.rc(f"effect give {BOT} minecraft:instant_health 1 10 true", "difficulty easy")
    time.sleep(1)
    health, start_y, deaths = dragon_hp(lab), where(lab)[1][1], lab.deaths(BOT)
    send(lab, "drache")
    start, lowest, highest, died = time.time(), 20.0, start_y, False
    hit_at = None
    while time.time() - start < READY and not died:
        time.sleep(0.5)
        died = lab.deaths(BOT) > deaths
        lowest = min(lowest, lab.number(BOT, "Health"))
        highest = max(highest, where(lab)[1][1])
        if health - dragon_hp(lab) >= DAMAGE and hit_at is None:
            hit_at = time.time()
        if hit_at is not None and time.time() - hit_at >= SETTLE:
            break
    damage = health - dragon_hp(lab) if not died else 0
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=minecraft:ender_dragon]", "kill @e[type=!player]")
    return {**judge_hits(damage, lowest, highest, start_y, died), "seconds": round(time.time() - start, 1)}


BREATH_FIGHT = 70    # so lange darf der Kampf gegen den sitzenden Drachen laufen (bis eine Atemphase vorbei ist)
BREATH_NEED = 6.0    # so viele Sekunden Atemphase (DragonPhase 5) muessen vorkommen
BREATH_LOSS = 8.0    # hoechstens so viel Leben darf der Atem kosten (zwei Treffer)


def judge_breath_fight(lowest: float, died: bool, breath_seconds: float) -> dict:
    """Gruen: Atemphase erlebt, ueberlebt, und der Atem kostet hoechstens BREATH_LOSS Leben."""
    lost = 20.0 - lowest
    return {"ok": breath_seconds >= BREATH_NEED and not died and lost <= BREATH_LOSS, "died": died,
            "breath": round(breath_seconds, 1), "lost": round(lost, 1)}


def breath_fight(lab) -> dict:
    """E10.3 im Kampf: der sitzende Drache atmet auf den Bot, waehrend er sich an seinen Kopf railt.
    Run 23: er stand 10 s in der Wolke, verlor 4 Leben je Sekunde und starb - der ruhende Laborfall
    (Szene Atemwolke) war trotzdem 8/8 gruen, weil dort kein Kampf lief."""
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=minecraft:ender_dragon]", "kill @e[type=!player]", f"clear {BOT}",
           "fill -30 -61 -30 30 -61 30 minecraft:stone", "fill -30 -60 -30 30 -45 30 minecraft:air",
           "setblock 0 -57 0 minecraft:bedrock",
           f"tp {BOT} 0 -60 4 0 0", f"effect clear {BOT}", f"effect give {BOT} minecraft:instant_health 1 10 true",
           f"give {BOT} minecraft:diamond_sword", f"give {BOT} minecraft:cooked_beef 8",
           *(f"item replace entity {BOT} armor.{slot} with minecraft:{item}" for slot, item in
             (("head", "diamond_helmet"), ("chest", "diamond_chestplate"), ("legs", "diamond_leggings"),
              ("feet", "diamond_boots"))))
    time.sleep(1)
    lab.rc("summon minecraft:ender_dragon 0 -40 0 {DragonPhase:3}")
    lab.wait(lambda: dragon_phase(lab) in (5, 6, 7), 25, "Drache sitzt nicht")
    lab.rc(f"effect give {BOT} minecraft:instant_health 1 10 true", "difficulty easy")
    time.sleep(1)
    deaths = lab.deaths(BOT)
    send(lab, "drache")
    start, lowest, died, breath = time.time(), 20.0, False, 0.0
    while time.time() - start < BREATH_FIGHT and not died and breath < BREATH_NEED:
        time.sleep(0.3)
        died = lab.deaths(BOT) > deaths
        lowest = min(lowest, lab.number(BOT, "Health"))
        if dragon_phase(lab) == 5:
            breath += 0.3
    send(lab, "@stop")
    lab.rc("difficulty peaceful", "kill @e[type=minecraft:ender_dragon]", "kill @e[type=!player]")
    return {**judge_breath_fight(lowest, died, breath), "seconds": round(time.time() - start, 1)}


SCENES = {"Atemwolke": in_breath, "Atemwolke im Kampf": breath_fight}
SITTING = {"Sitzender Drache": sitting_dragon}
