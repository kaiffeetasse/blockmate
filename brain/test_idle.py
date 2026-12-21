"""B25.1: Was er ohne Auftrag tut, und dass ein Auftrag immer vorgeht."""
import tempfile
import unittest
from pathlib import Path

from idle import BLICK, DAUER, NACH_STOPP, PAUSE, RUHE, VERGEBLICH, waehle
from orderbook import Auftragsbuch
from test_worker import Attrappe
from worker import Arbeiter

FELD = {"truhe": [5, 64, 5], "reif": 6, "leer": 0}
BAEUME = {"truhe": [9, 64, 9], "anzahl": 4}


class Koerper(Attrappe):
    def __init__(self):
        super().__init__()
        self.umfeld_, self.leben, self.essen = {}, 20, 40
        self.schalter, self.geschickt = {"ganze_baeume": True, "laub": True}, []

    def zustand(self):
        return {**super().zustand(), "leben": self.leben, "stuempfe": self.umfeld_.get("stuempfe", 0),
                "verhalten": dict(self.schalter)}

    def verhalten(self, schalter):
        self.geschickt.append(dict(schalter))
        self.schalter.update(schalter)
        return dict(self.schalter)

    def umfeld(self):
        self._da()
        return dict(self.umfeld_)

    def fertig(self, status="fertig"):
        self.auftrag_["status"] = status


class Wahl(unittest.TestCase):
    def setUp(self):
        self.k = Koerper()

    def wahl(self, umfeld, platz=None):
        self.k.umfeld_ = umfeld
        arbeit = waehle(self.k.zustand(), umfeld, platz, lambda art, anlass: False)
        return arbeit and arbeit.befehl

    def test_field_trees_and_stumps(self):
        self.assertEqual("tendfield 5 64 5", self.wahl({"feld": FELD, "baeume": BAEUME}))
        self.assertEqual("felltrees 9 64 9", self.wahl({"baeume": BAEUME}))
        self.assertEqual("replant", self.wahl({"stuempfe": 2}))
        self.assertIsNone(self.wahl({}))

    def test_empty_beds_need_seeds(self):
        leer = {"feld": {**FELD, "reif": 0, "leer": 3}}
        self.assertIsNone(self.wahl(leer))
        self.k.inventar = {"wheat_seeds": 4}
        self.assertEqual("tendfield 5 64 5", self.wahl(leer))

    def test_only_ballast_and_only_when_full(self):
        self.k.inventar = {"cobblestone": 300, "diamond": 5}
        self.assertIsNone(self.wahl({"eigene_truhe": True}))
        self.k.inventar = {"cobblestone": 64 * 30, "diamond": 5, "oak_log": 64 * 4}
        self.assertEqual(f"store cobblestone {64 * 30 - 32}", self.wahl({"eigene_truhe": True}))
        self.assertIsNone(self.wahl({"eigene_truhe": False}))

    def test_night_means_bed_but_never_the_last_one(self):
        self.k.zeit = 14000
        self.k.online = ["Kai", "Blockmate"]
        self.assertIsNone(self.wahl({"feld": FELD, "betten": 1}))
        self.assertEqual("sleep", self.wahl({"feld": FELD, "betten": 2}))
        self.k.essen = 0  # sonst ginge der Koerper vorher jagen
        self.assertIsNone(self.wahl({"betten": 2}))

    def test_weak_or_in_the_nether_he_stays(self):
        self.k.leben = 6
        self.assertIsNone(self.wahl({"feld": FELD}))

    def test_back_to_his_place(self):
        self.assertEqual("goto 10 64 -3", self.wahl({}, [10.5, 64.0, -2.5]))
        self.assertIsNone(self.wahl({}, [2.0, 64.0, 0.0]))
        self.assertIsNone(self.wahl({}, [200.0, 64.0, 0.0]))


class ImArbeiter(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.k, self.zeit = Koerper(), 1000.0
        self.buch = Auftragsbuch(Path(tmp.name) / "buch.json")
        self.a = Arbeiter(self.k, self.buch, ["Kai"], uhr=lambda: self.zeit, leerlauf=True)
        self.a.schritt()

    def warte(self, sekunden):
        self.zeit += sekunden
        self.a.schritt()

    def test_he_keeps_watch_at_once_and_only_once(self):
        for _ in range(5):
            self.warte(1)
        self.assertEqual(["standby"], self.k.befehle)

    def test_off_means_the_old_behaviour(self):
        k = Koerper()
        a = Arbeiter(k, self.buch, ["Kai"])
        a.schritt()
        self.assertEqual([], k.befehle)

    def test_work_only_after_a_quiet_while_then_watch_again(self):
        self.k.umfeld_ = {"feld": FELD}
        self.warte(RUHE - 1)
        self.assertEqual(["standby"], self.k.befehle)
        self.warte(2)
        self.assertEqual(["standby", "tendfield 5 64 5"], self.k.befehle)
        self.assertIn("field", self.a.bericht())
        self.k.fertig()
        self.warte(1)
        self.assertEqual("standby", self.k.befehle[-1])
        self.assertEqual([], self.k.gesagt)  # er redet nicht ungefragt in den Chat
        self.assertIn("While idle", self.a.protokoll[-1]["text"])
        self.assertEqual([], self.buch.liste())

    def test_unchanged_field_is_not_tried_again_soon(self):
        self.k.umfeld_ = {"feld": FELD}
        self.warte(RUHE + 1)
        self.k.fertig()
        self.warte(1)
        self.warte(PAUSE + 1)
        self.assertEqual(1, self.k.befehle.count("tendfield 5 64 5"))
        self.k.umfeld_ = {"feld": {**FELD, "reif": 9}}
        self.warte(BLICK + 1)
        self.assertEqual(2, self.k.befehle.count("tendfield 5 64 5"))

    def test_an_order_goes_first(self):
        self.k.umfeld_ = {"feld": FELD}
        self.warte(RUHE + 1)
        self.k.sagt("Kai", "hol 5 Holz")
        self.warte(1)
        self.assertEqual("get log 5", self.k.befehle[-1])
        self.k.inventar = {"oak_log": 5}
        self.warte(1)
        self.warte(1)
        self.assertEqual("standby", self.k.befehle[-1])

    def test_stop_means_quiet_but_awake(self):
        self.k.umfeld_ = {"feld": FELD}
        self.warte(RUHE + 1)
        self.k.sagt("Kai", "stopp")
        self.warte(1)
        self.assertIn("Stopped", self.k.gesagt[-1][1])
        self.warte(RUHE + BLICK)
        self.assertEqual("standby", self.k.befehle[-1])
        self.warte(NACH_STOPP)
        self.assertEqual("tendfield 5 64 5", self.k.befehle[-1])

    def test_endless_work_is_given_up(self):
        self.k.umfeld_ = {"baeume": BAEUME}
        self.warte(RUHE + 1)
        self.warte(DAUER + 1)
        self.assertEqual("standby", self.k.befehle[-1])
        self.warte(VERGEBLICH - 10)
        self.assertEqual(1, self.k.befehle.count("felltrees 9 64 9"))

    def test_a_question_to_the_player_keeps_him_waiting(self):
        self.k.umfeld_ = {"feld": FELD}
        self.a.offen["Kai"] = "geh zu {}"
        self.warte(RUHE + 1)
        self.assertEqual(["standby"], self.k.befehle)

    def test_switch_by_sentence_survives_a_restart(self):
        self.k.umfeld_ = {"feld": FELD}
        self.k.sagt("Kai", "mach nichts von selbst")
        self.warte(1)
        self.warte(RUHE + 1)
        self.assertEqual(["standby"], self.k.befehle)
        self.assertFalse(Auftragsbuch(self.buch.pfad).selbst)
        self.k.sagt("Kai", "beschäftige dich selbst")
        self.warte(1)
        self.warte(RUHE + 1)
        self.assertEqual("tendfield 5 64 5", self.k.befehle[-1])

    def test_dead_he_does_nothing_until_he_is_up(self):
        self.k.leben = 0
        self.k.fertig("gestoppt")
        self.warte(20)
        self.assertEqual(["standby"], self.k.befehle)
        self.k.leben = 20
        self.warte(1)
        self.assertEqual(["standby", "standby"], self.k.befehle)


class Saetze(unittest.TestCase):
    def test_sentences(self):
        from understand import verstehe
        for satz, art in (("mach nichts von selbst", "selbst_aus"), ("arbeite nicht von alleine", "selbst_aus"),
                          ("don't do anything on your own", "selbst_aus"), ("beschäftige dich selbst", "selbst_an"),
                          ("mach dich nützlich", "selbst_an"), ("keep yourself busy", "selbst_an"),
                          ("du darfst wieder von selbst arbeiten", "selbst_an")):
            with self.subTest(satz=satz):
                self.assertEqual(art, verstehe(satz, "Kai", {"dirt": ["dirt"]}, ["Kai"]).art)


if __name__ == "__main__":
    unittest.main()


class Schalter(unittest.TestCase):
    """B4.4: Verhalten laesst sich in den Einstellungen abschalten, jedes fuer sich."""

    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.pfad = Path(tmp.name) / "buch.json"
        self.k, self.zeit = Koerper(), 1000.0
        self.buch = Auftragsbuch(self.pfad)
        self.a = Arbeiter(self.k, self.buch, ["Kai"], uhr=lambda: self.zeit, leerlauf=True)

    def warte(self, sekunden):
        self.zeit += sekunden
        self.a.schritt()

    def test_old_books_keep_their_choice(self):
        self.pfad.write_text('{"auftraege": [], "selbst": false}', encoding="utf-8")
        buch = Auftragsbuch(self.pfad)
        self.assertFalse(buch.selbst)
        self.assertTrue(buch.verhalten["feld"])
        buch.verhalten["laub"] = False
        buch.sichern()
        self.assertEqual((False, False), (Auftragsbuch(self.pfad).selbst, Auftragsbuch(self.pfad).verhalten["laub"]))

    def test_a_job_switched_off_is_skipped(self):
        self.buch.verhalten["feld"] = False
        self.k.umfeld_ = {"feld": FELD, "baeume": BAEUME}
        self.warte(RUHE + 1)
        self.assertEqual("felltrees 9 64 9", self.k.befehle[-1])

    def test_without_defending_he_does_not_keep_watch(self):
        self.buch.verhalten["wehren"] = False
        for _ in range(3):
            self.warte(1)
        self.assertNotIn("standby", self.k.befehle)

    def test_body_gets_its_switches_once(self):
        self.buch.verhalten["laub"] = False
        self.warte(1)
        self.warte(1)
        self.assertEqual([{"ganze_baeume": True, "laub": False}], self.k.geschickt)
        self.k.schalter["laub"] = True  # Minecraft neu gestartet
        self.warte(1)
        self.assertEqual(2, len(self.k.geschickt))
