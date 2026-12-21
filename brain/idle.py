"""Was er ohne Auftrag tut: wach bleiben, sich wehren, essen und kleine Arbeiten in der Naehe. 0 Tokens, nur Regeln.

Der Koerper sieht nach, was es gibt (GET /umfeld), hier wird gewaehlt. Ein Auftrag geht immer vor: worker.py fragt nur,
solange keiner da ist, und jeder neue Befehl loest im Koerper den alten ab.
"""
from __future__ import annotations

import math
from typing import Callable, NamedTuple

from body_client import Abgelehnt, KoerperWeg

RUHE = 45            # Sekunden nach einem Auftrag oder Satz, bevor er sich etwas sucht
BLICK = 20           # Sekunden zwischen zwei Blicken in die Umgebung
PAUSE = 120          # Sekunden, bis er dieselbe Arbeit wieder anfaengt
NACH_STOPP = 900     # Sekunden. Wer "stopp" sagt, will Ruhe. Wehren und essen tut er trotzdem
VERGEBLICH = 1800    # Sekunden, wenn eine Arbeit nichts geaendert hat oder scheiterte
DAUER = 480          # Sekunden je Arbeit. Drei Baeume samt Nachpflanzen dauerten im Labor 200
NACHT_DAUER = 720    # Eine Nacht dauert 9 Minuten, dazu der Weg zum Bett
LEBEN = 12           # Schwaecher bleibt er stehen und erholt sich
VORRAT = 8           # Essenspunkte. Mit weniger ginge der Koerper vor "sleep" und "goto" erst jagen
WEIT, HEIM = 4, 48   # Bloecke: ab hier geht er an seinen Platz zurueck, weiter weg ist der Platz vergessen
NACHT = (12600, 23400)
PLAETZE, STAPEL = 36, 64
BALLAST = ("cobblestone", "cobbled_deepslate", "dirt", "gravel", "granite", "diorite", "andesite", "tuff", "netherrack",
           "sand", "rotten_flesh")
BEHALTEN = 32        # Bausteine braucht er zum Klettern
SAMEN = ("wheat_seeds", "beetroot_seeds")


class Arbeit(NamedTuple):
    art: str
    befehl: str
    text: str
    anlass: object = None  # derselbe Anlass noch einmal: die Arbeit hat nichts geaendert


def waehle(zustand: dict, umfeld: dict, platz: list | None, gesperrt: Callable[[str, object], bool]) -> Arbeit | None:
    """Die eine sinnvolle Arbeit, oder None. Nur Gutartiges: nichts entnehmen, nichts abreissen, keine Tiere toeten."""
    if zustand["dimension"] != "overworld" or zustand["leben"] < LEBEN:
        return None
    inventar, satt = zustand.get("inventar") or {}, zustand.get("essen", 0) >= VORRAT
    moeglich = []
    if NACHT[0] <= (zustand.get("zeit") or 0) % 24000 <= NACHT[1]:
        # Wer nie schlaeft, den greifen Phantome an. Ein Bett bleibt fuer jeden Spieler frei.
        andere = len([name for name in zustand.get("online") or [] if name != zustand.get("name")])
        if satt and umfeld.get("betten", 0) > andere:
            moeglich.append(Arbeit("schlafen", "sleep", "sleep through the night"))
    else:
        if (feld := umfeld.get("feld")) and (feld["reif"] or feld["leer"] and any(inventar.get(s) for s in SAMEN)):
            moeglich.append(Arbeit("feld", _bei("tendfield", feld), "work the field next to the chest",
                                   (*feld["truhe"], feld["reif"], feld["leer"])))
        if stuempfe := umfeld.get("stuempfe"):
            if satt and stuempfe == zustand.get("stuempfe"):  # der Koerper pflanzt alle, auch weit entfernte
                moeglich.append(Arbeit("pflanzen", "replant", "replant the trees I cut down", stuempfe))
        if baeume := umfeld.get("baeume"):
            moeglich.append(Arbeit("baeume", _bei("felltrees", baeume), "work on the tree farm next to the chest",
                                   (*baeume["truhe"], baeume["anzahl"])))
        if umfeld.get("eigene_truhe") and (ballast := _ballast(inventar)):
            moeglich.append(Arbeit("aufraeumen", "store {} {}".format(*ballast), "put {1} {0} into our chest".format(*ballast),
                                   ballast))
    if platz and satt and WEIT < math.dist(zustand["pos"], platz) <= HEIM:
        moeglich.append(Arbeit("heim", "goto {} {} {}".format(*(math.floor(zahl) for zahl in platz)),
                               "go back to where I was standing"))
    return next((arbeit for arbeit in moeglich if not gesperrt(arbeit.art, arbeit.anlass)), None)


def _bei(befehl: str, was: dict) -> str:
    return " ".join([befehl, *map(str, was["truhe"])])


def _ballast(inventar: dict[str, int]) -> tuple[str, int] | None:
    """Erst wenn es eng wird. Was ihm jemand zum Tragen gab, ruehrt er sonst nicht an."""
    if sum(math.ceil(zahl / STAPEL) for zahl in inventar.values() if zahl) < PLAETZE - 4:
        return None
    was = max(BALLAST, key=lambda name: inventar.get(name, 0))
    zuviel = inventar.get(was, 0) - BEHALTEN
    return (was, zuviel) if zuviel > 0 else None


class Leerlauf:
    def __init__(self, koerper, uhr: Callable[[], float], notiz: Callable[[str], None]) -> None:
        self.koerper, self.uhr, self.notiz = koerper, uhr, notiz
        self.arbeit: Arbeit | None = None
        self.platz: list | None = None
        self.nr, self.id, self.seit = 0, "", -math.inf
        self.ruhig_seit, self.geblickt, self.still_bis, self.wach_ab = uhr(), -math.inf, -math.inf, -math.inf
        self.gesperrt: dict[str, float] = {}
        self.vergeblich: dict[tuple, float] = {}

    def gestoert(self) -> None:
        """Ein Auftrag laeuft, oder jemand hat etwas gesagt."""
        self.ruhig_seit = self.uhr()

    def auftrag(self) -> None:
        self.gestoert()
        self.arbeit = self.platz = None

    def stopp(self) -> bool:
        """True: er war gerade an einer Arbeit."""
        lief, self.arbeit = self.arbeit is not None, None
        self.platz, self.still_bis = None, self.uhr() + NACH_STOPP
        return lief

    def takt(self, zustand: dict, frei: bool, verhalten: dict | None = None) -> None:
        """frei: niemand wartet auf eine Antwort, und er soll sich selbst beschaeftigen. verhalten: die Schalter."""
        erlaubt = (verhalten or {}).get
        koerper, jetzt = zustand["auftrag"], self.uhr()
        laeuft = koerper["status"] == "laeuft"
        if zustand["leben"] <= 0:
            self.arbeit = self.platz = None  # nach dem Aufstehen ist er woanders
            return
        if self.arbeit and koerper["id"] == self.id:
            if laeuft and frei and jetzt - self.seit <= (NACHT_DAUER if self.arbeit.art == "schlafen" else DAUER):
                return
            self._fertig(koerper["status"], jetzt)
            laeuft = False
        elif self.arbeit:
            self.arbeit = None  # Minecraft wurde neu gestartet
        if self.platz is None:
            self.platz = list(zustand["pos"])
        if frei and jetzt >= self.still_bis and jetzt - self.ruhig_seit >= RUHE and jetzt - self.geblickt >= BLICK:
            self.geblickt = jetzt
            try:
                umfeld = self.koerper.umfeld()
            except (Abgelehnt, KoerperWeg):
                umfeld = {}
            if math.dist(zustand["pos"], self.platz) > HEIM:
                self.platz = list(zustand["pos"])
            if arbeit := waehle(zustand, umfeld, self.platz,
                                lambda art, anlass: not erlaubt(art, True) or self._gesperrt(art, anlass)):
                self.arbeit, self.seit = arbeit, jetzt
                self._befehl("idle", arbeit.befehl)
                return
        if not erlaubt("wehren", True):
            if laeuft and str(koerper["id"]).startswith("standby"):
                self.koerper.stopp()
            return
        if not (laeuft and str(koerper["id"]).startswith("standby")) and jetzt >= self.wach_ab:
            self.wach_ab = jetzt + 10  # lehnt der Koerper ab, nicht jeden Takt fragen
            self._befehl("standby", "standby")

    def _befehl(self, art: str, befehl: str) -> None:
        self.nr += 1
        self.id = f"{art}-{self.nr}"
        try:
            self.koerper.auftrag(self.id, befehl)
        except Abgelehnt:
            if self.arbeit:
                self.gesperrt[self.arbeit.art] = self.uhr() + VERGEBLICH
                self.arbeit = None

    def _gesperrt(self, art: str, anlass: object) -> bool:
        return self.uhr() < max(self.gesperrt.get(art, -math.inf), self.vergeblich.get((art, anlass), -math.inf))

    def _fertig(self, status: str, jetzt: float) -> None:
        arbeit, self.arbeit = self.arbeit, None
        self.wach_ab = -math.inf
        self.gesperrt[arbeit.art] = jetzt + (PAUSE if status == "fertig" else VERGEBLICH)
        if arbeit.anlass is not None:
            self.vergeblich[(arbeit.art, arbeit.anlass)] = jetzt + VERGEBLICH
        if status == "fertig" and arbeit.art != "heim":
            self.notiz(f"While idle: {arbeit.text}, done.")
