"""Env-gated real-game check of the agent loop with real LLM calls.

Normal tests and daily CI never run this, because it spends model tokens. To run it explicitly:

  cd body && ./gradlew labCommands
  BLOCKMATE_AGENT_LAB=1 python3 lab/lab.py A1 --runs 1

Without BLOCKMATE_AGENT_LAB=1 it aborts before starting anything. The optional
BLOCKMATE_AGENT_LAB_BUDGET (default 0.02 USD) caps the model spend in the brain process.
What counts is the server state and the saved order book, not the bot's text.
"""
from __future__ import annotations

import json
import os
import sys
import time
from pathlib import Path

from chest import CHEST, release
from talk import BOT, KAI, amount, prepare
from wait import where, soon
from world import LabError

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "scripts"))
import models  # noqa: E402

DEFAULT_TEXT = "bring mir 3 erde, dann komm her"
DEFAULT_BUDGET = "0.02"
HYBRID_BUDGET = "0.10"  # fuer alle Durchgaenge zusammen


def gate() -> None:
    if os.environ.get("BLOCKMATE_AGENT_LAB") != "1":
        raise LabError("Agent lab spends real model tokens: set BLOCKMATE_AGENT_LAB=1 to run it")


def orders(lab) -> list[dict]:
    book = lab.client / "book.json"
    try:
        return list(json.loads(book.read_text(encoding="utf-8")).get("auftraege", []))
    except (OSError, ValueError):
        return []


def metrics(lab) -> list[dict]:
    file = lab.client / "cache" / "metrics.jsonl"
    try:
        return [json.loads(line) for line in file.read_text(encoding="utf-8").splitlines() if line.strip()]
    except (OSError, ValueError):
        return []


def flow(lab) -> dict:
    gate()
    text = os.environ.get("BLOCKMATE_AGENT_LAB_TEXT") or DEFAULT_TEXT
    lab.model = True
    lab.agent = "force"
    lab.agent_timeout = 60
    lab.agent_budget = os.environ.get("BLOCKMATE_AGENT_LAB_BUDGET") or DEFAULT_BUDGET
    kai = prepare(lab)
    if "model: yes" not in lab.brain_log.read_text(errors="replace"):
        raise LabError("The brain has no model key, so the agent lab cannot run without tokens.")
    metric_before = len(metrics(lab))
    start = time.time()
    kai.whisper(BOT, text)
    done = soon(lambda: any(
        any(etappe.get("art") == "holen" and etappe.get("status") == "fertig" for etappe in auftrag.get("etappen", []))
        and any(etappe.get("art") == "kommen" and etappe.get("status") == "fertig" for etappe in auftrag2.get("etappen", []))
        for auftrag in orders(lab) for auftrag2 in orders(lab)
    ), 120)
    # Fall back to checking the final state if the model combined/chopped the stages differently.
    dirt = amount(lab, KAI, "dirt")
    distance = round(((where(lab, BOT)[0] - where(lab, KAI)[0]) ** 2
                      + (where(lab, BOT)[2] - where(lab, KAI)[2]) ** 2) ** 0.5, 1)
    if done is None and dirt >= 3 and distance <= 8:
        # two separate orders are the proof of at least two tool calls
        done = soon(lambda: len(orders(lab)) >= 2 and any(
            etappe.get("art") == "kommen" and etappe.get("status") == "fertig"
            for auftrag in orders(lab) for etappe in auftrag.get("etappen", [])), 10)
    soon(lambda: any(m.get("route") == "agent" for m in metrics(lab)[metric_before:]), 30)
    metrik = metrics(lab)[metric_before:]
    agent_metrik = [m for m in metrik if m.get("route") == "agent"]
    tokens = sum(int(m.get("tokens", 0)) for m in agent_metrik)
    usd = round(sum(float(m.get("usd", 0)) for m in agent_metrik), 6)
    budget = float(lab.agent_budget)
    ok = bool(agent_metrik) and tokens > 0 and usd <= budget and dirt >= 3 and distance <= 8 \
        and any(etappe.get("art") == "holen" for auftrag in orders(lab) for etappe in auftrag.get("etappen", [])) \
        and any(etappe.get("art") == "kommen" for auftrag in orders(lab) for etappe in auftrag.get("etappen", []))
    return {"ok": ok, "text": text, "done": done, "kai_dirt": dirt, "distance": distance,
            "orders": [(a.get("text"), a.get("status"), [e.get("art") for e in a.get("etappen", [])])
                       for a in orders(lab)],
            "tokens": tokens, "usd": usd, "budget": budget, "agent_calls": len(agent_metrik),
            "seconds": round(time.time() - start, 1)}


def hybrid(lab) -> tuple:
    """Wie live: Regeln, dann Planer, der Agent nur fuer den Rest."""
    gate()
    lab.model, lab.agent = True, "hybrid"
    if not hasattr(lab, "kai"):  # das Gehirn liest das Limit nur beim Start, und es gilt fuer den ganzen Tag
        extra = float(os.environ.get("BLOCKMATE_AGENT_LAB_BUDGET") or HYBRID_BUDGET)
        lab.agent_budget = models.spent() + extra
    return prepare(lab), len(metrics(lab))


def cost(lab, before: int) -> dict:
    new = [m for m in metrics(lab)[before:] if m.get("route") == "agent"]
    return {"agent_calls": len(new), "tokens": sum(int(m.get("tokens", 0)) for m in new),
            "usd": round(sum(float(m.get("usd", 0)) for m in new), 6)}


def tried(lab) -> list:
    return [(a.get("status"), [e.get("text") for e in a.get("etappen", [])]) for a in orders(lab)][-8:]


def depends_on_what_is_found(lab) -> dict:
    """Was er bringen soll, weiss er erst nach dem Blick in die Truhe. Ein fester Plan reicht dafuer nicht."""
    kai, before = hybrid(lab)
    x, y, z = CHEST
    lab.rc(f"setblock {x} {y} {z} minecraft:chest[facing=north]",
           f"item replace block {x} {y} {z} container.0 with minecraft:bread 3",
           f"item replace block {x} {y} {z} container.1 with minecraft:iron_ingot 4")
    release(lab, True)
    start = time.time()
    kai.whisper(BOT, "schau in die Truhe neben mir und bring mir alles davon, was man essen kann")
    soon(lambda: cost(lab, before)["agent_calls"] >= 1, 180)
    time.sleep(3)  # Geworfenes laesst sich erst nach 2 Sekunden aufheben
    bread, iron, spent = amount(lab, KAI, "bread"), amount(lab, KAI, "iron_ingot"), cost(lab, before)
    return {"ok": bread == 3 and iron == 0 and spent["agent_calls"] == 1 and spent["tokens"] > 0, "kai_bread": bread, "kai_iron": iron, **spent,
            "orders": tried(lab), "seconds": round(time.time() - start, 1)}


def takes_over_a_failure(lab) -> dict:
    """Die Regel kennt den Satz, aber es gibt kein Pferd. Der Agent uebernimmt genau einmal und sagt ehrlich, was fehlt."""
    kai, before = hybrid(lab)
    lab.rc("kill @e[type=horse]")
    start, heard = time.time(), len(kai.heard)
    kai.whisper(BOT, "reite auf dem pferd")
    failed = kai.wait_for("Failed", 240, heard)
    soon(lambda: cost(lab, before)["agent_calls"] >= 1, 1200)
    time.sleep(15)  # ein zweiter Agent darf nicht folgen
    spent, said = cost(lab, before), kai.heard[heard:]
    return {"ok": failed and spent["agent_calls"] == 1 and spent["tokens"] > 0 and not any("I am riding" in str(line) for line in said),
            "failed": failed, **spent, "orders": tried(lab), "seconds": round(time.time() - start, 1)}


SCENES = {"Agent bring + come (real model, env-gated)": flow}
HYBRID = {"Truhe, was essbar ist": depends_on_what_is_found, "kein Pferd da": takes_over_a_failure}
