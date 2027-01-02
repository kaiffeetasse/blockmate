#!/usr/bin/env python3
"""Test lab (T2): plays a scenario several times with a real server and client.

  cd body && ./gradlew labCommands
  python3 lab/lab.py U1.2              # 8 runs per scenario
  python3 lab/lab.py U1.2 --write      # enter the result in the skilltree (8 runs per scene)
  python3 lab/lab.py U1.2 --runs 1 --only eat   # quick check: one scene, one run
  python3 lab/lab.py U1.2 --write --parallel      # same, two scenes at a time on a machine that is not busy
  python3 lab/lab.py changed --runs 3  # only tests concerned by changes since origin/main (or --from REV)
  python3 lab/lab.py all --runs 3      # replay all previously green lab tests
"""
from __future__ import annotations

import argparse
import datetime
import json
import os
import queue
import signal
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor

import affected
import agentflow
import animal
import answers
import armor
import bank
import barter
import bow
import build
import chest
import chestlook
import creeper
import crystal
import craftwood
import describe
import dragon
import dig
import dye
import eat
import enderman
import eyes
import fall
import fire
import farm
import fight
import milk
import hiccup
import horse
import boat
import repair
import respawn
import standby
import brew
import enchant
import trade
import fishing
import animalcare
import digup
import discover
import doorlever
import netherportal
import portalfloor
import bed
import night
import forest
import fortress
import guard
import hunger
import jump
import kill
import lava
import light
import place
import portal
import protect
import retreat
import provisions
import schematic
import sea
import shape
import sleep
import smelt
import store
import stronghold
import stuck
import survive
import swamp
import lootchest
import swarm
import swing
import talk
import tree
import values
import wait
import wear
import worn
import wounded
import water
from world import BODY, DEFAULT_PORT, Lab, LabError

CHECKS = {"U1.2": eat.SCENES, "U2.2": retreat.SCENES, "U2.5": retreat.OUT, "U2.6": swarm.SWARM, "U2.7": wounded.FAR, "U9.5": bed.STORM, "U2.3": wounded.SCENES, "E8.4": portal.SCENES, "U12.4": armor.SCENES, "U13.2": enderman.SCENES, "U13.3": enderman.ROOF,
          "U8.2": provisions.SCENES, "U3.2": fight.SCENES,
          "M1.2": bow.SCENES, "M1.3": bow.MOVING,
          "E9.3": crystal.SHOOT, "E9.4": crystal.CLIMB,
          "B15.3": talk.DELIVER, "B16.2": talk.STOP, "B17.2": talk.IMPOSSIBLE, "B15.4": talk.WILD,
          "B18.2": talk.HOME, "B19.2": protect.SCENES,
          "B11.2": build.HUT, "B11.4": build.HOUSE, "B12.2": describe.SCENES, "B20.2": chest.SCENES, "B20.3": store.SCENES,
          "B22.2": schematic.SCENES, "B22.3": schematic.CHAT,
          "B2.1": wait.WAIT, "B2.2": wait.COME, "B3.2": guard.SCENES,
          "B4.2": forest.SCENES, "B4.4": forest.WHOLE, "B4.5": forest.ONE_BY_ONE, "U8.3": hunger.SCENES, "U8.6": worn.SCENES, "E2.4": smelt.SCENES, "U9.3": sleep.SCENES, "U12.5": wear.SCENES, "B19.3": place.SCENES, "U3.3": kill.SCENES, "B21.3": answers.SCENES, "E1.4": tree.SCENES, "E1.2": tree.FELL, "E1.3": craftwood.SCENES, "B4.3": tree.PLANT, "E2.5": dye.SCENES, "B7.3": milk.SCENES, "B2.3": animal.SCENES, "B2.4": jump.SCENES, "B9.3": chestlook.LOOK, "B8.3": chestlook.SORT, "B6.3": farm.SCENES, "B19.4": dig.SCENES, "B12.3": shape.SCENES, "B10.3": netherportal.SCENES, "B19.5": doorlever.SCENES, "B2.5": discover.SCENES, "B7.4": animalcare.SCENES, "M3.3": fishing.SCENES, "M5.4": trade.SCENES, "B14.2": light.SCENES,
          "M6.4": enchant.SCENES, "M8.4": brew.SCENES, "A1": agentflow.SCENES, "A2": agentflow.HYBRID, "U7.2": stuck.SCENES, "U7.14": digup.DIG_UP, "U7.15": swamp.SCENES, "U7.3": survive.BREAK_OUT, "U7.5": survive.CREVICE, "B13.3": repair.SCENES, "B2.6": boat.SCENES, "B2.7": horse.SCENES, "U5.2": respawn.BACK, "U5.3": respawn.SCENES, "U5.4": respawn.AGAIN, "U5.5": respawn.ATTACKED,
          "U4.2": lava.ISLAND, "U4.4": lava.QUENCH, "U4.5": lava.OVER, "U4.6": lava.HUNGRY, "U6.2": values.SECURE, "U6.3": values.SECURE, "U6.4": values.KEEP, "U6.5": values.HOME, "U4.3": lava.SEAL, "B25.2": standby.SAFE, "B25.3": standby.FIELD, "B25.4": standby.TREES, "E10.3": dragon.SCENES, "E10.4": dragon.SITTING, "E10.6": dragon.ON_TOWER, "U9.2": night.SCENES, "U9.4": bed.SCENES, "U10.2": creeper.SCENES, "U11.1": water.SCENES, "U11.2": fire.SCENES, "U11.3": fall.SCENES, "U11.4": bank.SCENES, "U12.2": armor.SCENES_BEST, "U7.10": hiccup.SCENES, "U7.11": portalfloor.SCENES, "U7.12": swing.SCENES, "U7.13": fortress.SCENES, "U7.17": fortress.FOREST, "U7.18": lootchest.SCENES,
          "E7.3": eyes.SCENES, "E7.2": barter.SCENES, "E7.1": enderman.PEARLS, "E8.2": stronghold.SCENES,
          "E8.3": stronghold.ENTER, "E8.6": sea.SEA}
FULL = 8              # runs per scenario needed for a green test
TESTS = BODY.parent / "docs/skilltree/tests.json"


def green(tests: dict) -> list[str]:
    """Labortests, die laut Skilltree bestanden sind. Sie duerfen nicht wieder rot werden."""
    return [check for check in CHECKS if check in tests and tests[check]["passed"] == tests[check]["of"]]


def modules() -> dict[str, str]:
    """Labortest -> Datei, in der seine Szenen stehen."""
    return {check: next(iter(scenes.values())).__module__ for check, scenes in CHECKS.items()}


def chosen(check: str, only: list[str] | None) -> list[str]:
    """Der genaue Name geht vor, sonst zaehlt das Teilwort."""
    names = list(CHECKS[check])
    return [name for name in names if not only or name in only
            or any(word not in names and word.lower() in name.lower() for word in only)]


def side_by_side(check: str, runs: int, scenes: list[str]) -> int:
    """Je Szene ein eigenes Labor, zwei gleichzeitig. Unter Last haengt der Server (U7.10), dann nacheinander."""
    labs = 2 if os.getloadavg()[0] < os.cpu_count() / 2 else 1
    ports: queue.SimpleQueue[int] = queue.SimpleQueue()
    for number in range(labs):
        ports.put(DEFAULT_PORT + 10 * number)

    def one(scene: str) -> int:
        port = ports.get()
        try:
            done = subprocess.run([sys.executable, __file__, check, "--runs", str(runs), "--only", scene],
                                  env={**os.environ, "BLOCKMATE_LAB_PORT": str(port)}, capture_output=True, text=True)
        finally:
            ports.put(port)
        print(done.stdout + done.stderr, end="", flush=True)
        if done.returncode not in (0, 1) or "Traceback" in done.stderr:
            raise LabError(f"{scene}: exit {done.returncode}")
        return done.stdout.count("\nok  ") + done.stdout.startswith("ok  ")

    with ThreadPoolExecutor(labs) as pool:
        return sum(pool.map(one, scenes))


def play(check: str, runs: int, only: list[str] | None = None) -> int:
    """Jeder Test bekommt eine frische Welt, sonst stoert der eine den naechsten."""
    scenes = {name: CHECKS[check][name] for name in chosen(check, only)}
    if not scenes:
        raise SystemExit(f"keine Szene passt zu {only} (vorhanden: {', '.join(CHECKS[check])})")
    passed = 0
    with Lab() as lab:
        for name, scene in scenes.items():
            for number in range(1, runs + 1):
                result = scene(lab)
                passed += result["ok"]
                print(f"{'ok ' if result['ok'] else 'RED'} {name} {number}/{runs} "
                      + json.dumps(result, ensure_ascii=False), flush=True)
    return passed


def still_green(check: str, runs: int, only: list[str] | None = None) -> bool:
    """Ein Kampf geht selten auch mal schief. Nach einem Ausfall muss der Test mit vollen 8 Durchgaengen sauber sein."""
    for number in (runs, FULL):
        total = number * len(CHECKS[check])
        passed = play(check, number, only) if only else play(check, number)
        print(f"{check}: {passed} of {total}", flush=True)
        if passed == total:
            return True
        if number == runs:
            print(f"FLAKY: {check}, retrying with {FULL} runs per scenario", flush=True)
    return False


def write(check: str, passed: int, total: int, scenes: list[str]) -> None:
    tests = json.loads(TESTS.read_text(encoding="utf-8"))
    tests[check] = {"passed": passed, "of": total, "date": datetime.date.today().isoformat(),
                    "note": f"body/lab, scenarios: {', '.join(scenes)}"}
    TESTS.write_text(json.dumps(tests, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    subprocess.run([sys.executable, BODY.parent / "scripts/skilltree.py"], check=True, stdout=subprocess.DEVNULL)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("check", choices=[*CHECKS, "all", "changed"])
    parser.add_argument("--from", dest="base", default="origin/main", help="comparison base for changed")
    parser.add_argument("--list", action="store_true", help="with all or changed: only show the selection")
    parser.add_argument("--runs", type=int, default=FULL)
    parser.add_argument("--only", action="append", default=None,
                        help="nur Szenen, deren Name diesen Text enthaelt (Teilwort, mehrfach erlaubt)")
    parser.add_argument("--write", action="store_true", help="enter the result in docs/skilltree/tests.json")
    parser.add_argument("--parallel", action="store_true", help="two scenes at a time, each in its own lab (about 12 GB)")
    args = parser.parse_args()
    if args.runs < 1:
        parser.error("--runs must be at least 1")
    if args.write and args.check in ("all", "changed"):
        parser.error("--write only with a single test")
    if args.parallel and args.check in ("all", "changed"):
        parser.error("--parallel only with a single test")
    if args.write and args.only:
        parser.error("--write needs all scenes; --only is for quick checks")
    signal.signal(signal.SIGTERM, lambda *_: sys.exit(143))  # damit Lab aufraeumt
    try:
        if args.check in ("all", "changed"):
            checks = green(json.loads(TESTS.read_text(encoding="utf-8")))
            if args.check == "changed":
                concerned = affected.affected(args.base, modules())
                checks = [check for check in checks if check in concerned]
            print(f"Selected: {', '.join(checks) or 'nothing'}", flush=True)
            if args.list or not checks:
                return 0
            red = [check for check in checks if not still_green(check, args.runs)]
            print(f"RED: {', '.join(red)}" if red else f"All green: {', '.join(checks)}")
            return 1 if red else 0
        scenes = chosen(args.check, args.only)
        if not scenes:
            print(f"keine Szene passt zu {args.only} (vorhanden: {', '.join(CHECKS[args.check])})", file=sys.stderr)
            return 2
        total = args.runs * len(scenes)
        passed = (side_by_side(args.check, args.runs, scenes) if args.parallel
                  else play(args.check, args.runs, args.only))
    except LabError as error:
        print(f"Lab aborted: {error}", file=sys.stderr)
        return 2
    print(f"{args.check}: {passed} of {total}")
    if args.write:
        write(args.check, passed, total, list(CHECKS[args.check]))
    return 0 if passed == total else 1


if __name__ == "__main__":
    raise SystemExit(main())
