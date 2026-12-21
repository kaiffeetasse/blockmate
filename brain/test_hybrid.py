"""Mischbetrieb: Regeln und Planer zuerst, der Agent nur fuer Schweres, Unverstandenes und Gescheitertes."""
import json
import tempfile
import time
import unittest
from pathlib import Path
from unittest import mock

import agent
import planner
from orderbook import Auftragsbuch
from plans import Plans
from test_agent import LLM, antwort_text, antwort_tool
from test_tools import Umgebung
from test_worker import Attrappe
from tools import AKTIONEN, Werkzeuge
from understand import Etappe
from worker import RUNDEN, Arbeiter


class Mischbetrieb(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.ordner, self.k = Path(tmp.name), Attrappe()
        self.buch = Auftragsbuch(self.ordner / "buch.json")
        self.gefragt = []

    def arbeiter(self, antworten=("Vom Agenten.",), plan=None, **werte):
        llm = LLM([antwort_text(a) if isinstance(a, str) else a for a in antworten])

        def lauf(satz, werkzeuge, abbruch, spur, timeout):
            self.gefragt.append(satz)
            return agent.laufen(satz, werkzeuge, abbruch=abbruch, spur=spur, timeout=timeout,
                                modelle=("fake",), frage=llm)
        a = Arbeiter(self.k, self.buch, ["Kai"], planer=(lambda s, k, z, fertig: fertig(*plan)) if plan else None,
                     agent=lauf, agent_spaet=True, agent_timeout=5.0, **werte)
        a.schritt()
        return a

    def treibe(self, a, bedingung, sekunden=3.0):
        ende = time.monotonic() + sekunden
        while time.monotonic() < ende:
            a.schritt()
            if bedingung():
                return True
            time.sleep(0.005)
        return False

    def gesagt(self, text):
        return any(text in zeile for _, zeile in self.k.gesagt)

    def test_rules_stay_first(self):
        a = self.arbeiter()
        self.k.sagt("Kai", "hol 5 Holz")
        a.schritt()
        self.assertEqual((["get log 5"], []), (self.k.befehle, self.gefragt))

    def test_planner_answers_what_it_can(self):
        for plan in (([Etappe("holen", "dirt", 3)], ""), ([], "Haha, guter Witz.")):
            with self.subTest(plan=plan):
                a = self.arbeiter(plan=plan)
                self.k.sagt("Kai", "mach irgendwas tolles")
                for _ in range(3):
                    a.schritt()
                self.assertEqual([], self.gefragt)

    def test_agent_takes_what_the_planner_cannot(self):
        for antwort in (planner.AN_AGENT, planner.NICHT_VERSTANDEN, "I cannot get that: foo."):
            with self.subTest(antwort=antwort):
                self.gefragt.clear()
                self.k.gesagt.clear()
                a = self.arbeiter(plan=([], antwort))
                self.k.sagt("Kai", "mach irgendwas tolles")
                self.assertTrue(self.treibe(a, lambda: self.gesagt("Vom Agenten.")))
                self.assertEqual(["mach irgendwas tolles"], self.gefragt)
                self.assertFalse(self.gesagt(antwort))

    def test_agent_takes_over_once_when_an_order_fails(self):
        a = self.arbeiter()
        self.k.sagt("Kai", "hol 5 Holz")
        a.schritt()
        for _ in range(RUNDEN):
            self.k.auftrag_["status"] = "fertig"  # der Koerper gibt auf, gemessen ist nichts
            a.schritt()
        self.assertTrue(self.treibe(a, lambda: self.gesagt("Vom Agenten.")))
        self.assertEqual(1, len(self.gefragt))
        self.assertIn("hol 5 Holz", self.gefragt[0])
        self.assertIn("without measurable progress", self.gefragt[0])
        self.assertEqual("hol 5 Holz", self.buch.liste()[-1]["text"])

    def test_failed_agent_order_does_not_start_another_agent(self):
        a = self.arbeiter([antwort_tool("get_item", {"item": "log", "count": 2}), "Geht nicht."],
                          plan=([], planner.AN_AGENT))
        self.k.sagt("Kai", "mach irgendwas tolles")
        self.assertTrue(self.treibe(a, lambda: "get log 2" in self.k.befehle))

        def fertig():
            if self.k.auftrag_.get("status") == "laeuft":
                self.k.auftrag_["status"] = "fertig"
            return self.gesagt("Geht nicht.")
        self.assertTrue(self.treibe(a, fertig))
        self.assertEqual(1, len(self.gefragt))

    def test_stop_and_missing_player_do_not_start_the_agent(self):
        a = self.arbeiter()
        self.k.sagt("Kai", "hol 5 Holz")
        a.schritt()
        self.k.sagt("Kai", "stopp")
        a.schritt()
        self.k.spieler = {}
        self.k.sagt("Kai", "komm her")
        for _ in range(3):
            a.schritt()
        self.assertEqual([], self.gefragt)

    def test_question_does_not_abort_a_running_agent(self):
        a = self.arbeiter([antwort_tool("get_item", {"item": "log", "count": 2})], plan=([], planner.AN_AGENT))
        self.k.sagt("Kai", "mach irgendwas tolles")
        self.assertTrue(self.treibe(a, lambda: "get log 2" in self.k.befehle))
        for frage in ("was machst du?", "wie geht es dir?"):
            self.k.sagt("Kai", frage)
            a.schritt()
        self.assertTrue(a._agent_aktiv())
        self.assertEqual("laeuft", self.buch.liste()[-1]["status"])
        a.stopp()

    def test_handover_is_never_cached(self):
        plans = Plans(self.ordner / "plans.json")
        plans.merken("mach was", [], planner.AN_AGENT, {}, {})
        self.assertIsNone(plans.holen_mit_todos("mach was", {}, {}))


class Zeit(unittest.TestCase):
    def test_work_in_the_game_does_not_count_as_thinking(self):
        class Langsam(Umgebung):
            def agent_warte(self, nr, timeout, abbruch=None, endlos=False):
                self.frist = timeout
                time.sleep(0.3)
                return {"status": "fertig", "grund": None}
        u = Langsam()
        llm = LLM([antwort_tool("get_item", {"item": "log", "count": 1}), antwort_text("Fertig.")])
        ergebnis = agent.laufen("mach", Werkzeuge(u, "Kai", "web", "mach"), timeout=0.2, modelle=("fake",), frage=llm)
        self.assertEqual("Fertig.", ergebnis["antwort"])
        self.assertGreater(u.frist, 600)


class Aktionen(unittest.TestCase):
    def setUp(self):
        self.u = Umgebung()
        self.u.katalog |= {"iron_sword": ["iron_sword"], "cobblestone": ["cobblestone"]}
        self.w = Werkzeuge(self.u, "Kai", "web", "mach das", voll=True)

    def test_every_stage_of_the_planner_is_reachable(self):
        """Neue Faehigkeit im Planer ohne Aktion fuer den Agenten faellt hier auf."""
        import re
        arten = set(re.findall(r'"art":"(\w+)"', planner.AUFTRAG)) - {"holen", "bringen", "kommen", "folgen", "gehen"}
        self.assertEqual(set(), arten - {art for art, _ in AKTIONEN.values()})

    def test_action_becomes_a_checked_stage(self):
        for argumente, etappe in (
                ({"action": "kill", "target": "zombie", "count": 3}, Etappe("toeten", "zombie", 3)),
                ({"action": "enchant", "target": "iron_sword"}, Etappe("verzaubern", "iron_sword", 1)),
                ({"action": "open_door"}, Etappe("benutzen", "door", 1)),
                ({"action": "build_wall", "target": "cobblestone", "length": 4, "height": 3},
                 Etappe("mauer", "cobblestone", 12, ziel=[4, 3])),
                ({"action": "store_in_chest", "target": "log", "count": 2}, Etappe("ablegen", "log", 2))):
            with self.subTest(argumente=argumente):
                self.assertTrue(self.w.ausfuehren("do_action", argumente)["ok"])
                self.assertEqual([etappe], self.u.gestartet[-1][3])

    def test_bad_targets_start_nothing(self):
        for argumente in ({"action": "kill", "target": "Mia"}, {"action": "enchant", "target": "bedrock"},
                          {"action": "kill"}, {"action": "op"}, {"action": "store_in_chest", "target": "log", "count": 9}):
            with self.subTest(argumente=argumente):
                self.assertFalse(self.w.ausfuehren("do_action", argumente)["ok"])
        self.assertEqual([], self.u.gestartet)

    def test_endless_search_is_capped(self):
        fristen = []
        self.u.agent_warte = lambda nr, timeout, abbruch=None, endlos=False: fristen.append(timeout) or self.u.status
        self.w.ausfuehren("do_action", {"action": "go_to_animal", "target": "horse"}, timeout=agent.ARBEIT)
        self.w.ausfuehren("go_to", {"height": 70}, timeout=agent.ARBEIT)
        self.w.ausfuehren("go_to", {"x": 900, "z": 0}, timeout=agent.ARBEIT)
        self.assertEqual([120.0, 120.0, 900.0], fristen)

    def test_found_things_reach_the_model(self):
        self.u.status = {"status": "fertig", "grund": None, "found": [100, 64, 8]}
        self.assertEqual([100, 64, 8], self.w.ausfuehren("do_action", {"action": "find_village"})["found"])

    def test_agent_gets_the_common_tools_for_any_sentence(self):
        namen = {s["function"]["name"] for s in self.w.schemas()}
        self.assertLessEqual({"do_action", "get_item", "go_to", "wiki_search"}, namen)


class Planer(unittest.TestCase):
    def test_handover_only_when_an_agent_stands_behind(self):
        antwort = {"choices": [{"message": {"content": json.dumps({"etappen": [], "agent": True})}}], "usage": {}}
        for hilfe in (True, False):
            with self.subTest(hilfe=hilfe), mock.patch.object(planner, "_post", return_value=antwort) as post, \
                    mock.patch.object(planner, "_merke_kosten"), mock.patch.object(planner.models, "_key", return_value="x"):
                _, text = planner.planen("x", {}, {}, ("frei",), hilfe=hilfe)
                system = post.call_args.args[2]["messages"][0]["content"]
                self.assertEqual(hilfe, planner.HILFE in system)
                self.assertEqual(planner.AN_AGENT if hilfe else planner.NICHT_VERSTANDEN, text)


if __name__ == "__main__":
    unittest.main()
