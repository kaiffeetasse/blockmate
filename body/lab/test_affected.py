#!/usr/bin/env python3
"""Tests fuer die Auswahl der betroffenen Labortests. Ohne Git, ohne Minecraft."""
import unittest

import affected
import lab

JAVA = "body/src/main/java/gg/kai/body/"


class Concerned(unittest.TestCase):
    def chosen(self, path: str, text: str = "", diff: str = "") -> set[str]:
        return affected.concerned(path, text, diff, lab.modules())

    def test_java_file_names_its_test(self):
        self.assertEqual(self.chosen(JAVA + "BoatTask.java", "/** B2.6: ins Boot */"), {"B2.6"})

    def test_ability_or_logic_number_means_its_lab_tests(self):
        self.assertEqual(self.chosen(JAVA + "Forester.java", "/** B4: Setzlinge */"), {"B4.2", "B4.3", "B4.4", "B4.5"})
        self.assertEqual(self.chosen(JAVA + "decide/Torches.java", "// B14.1"), {"B14.2"})

    def test_shared_file_counts_only_changed_lines(self):
        text = "B2.3 B2.4 B2.5 B2.6 B2.7"
        self.assertEqual(self.chosen(JAVA + "api/Api.java", text, "+ // B2.7"), {"B2.7"})

    def test_unknown_code_gets_the_smoke_tests(self):
        self.assertEqual(self.chosen(JAVA + "api/Events.java", "class Events {}"), set(affected.SMOKE))
        self.assertEqual(self.chosen("body/lab/world.py"), set(affected.SMOKE))
        self.assertEqual(self.chosen("brain/understand.py"), set(affected.SMOKE))

    def test_scene_file_selects_its_own_tests(self):
        self.assertEqual(self.chosen("body/lab/horse.py"), {"B2.7"})

    def test_docs_and_unit_tests_need_no_lab(self):
        for path in ("docs/ROADMAP.md", "brain/test_worker.py", "body/lab/test_lab.py",
                     "body/src/test/java/gg/kai/body/decide/ProvisionsTest.java"):
            self.assertEqual(self.chosen(path, "B2.6"), set())

    def test_every_named_test_exists(self):
        for check in {*affected.SMOKE, *(check for checks in affected.OWNERS.values() for check in checks)}:
            self.assertIn(check, lab.CHECKS)


if __name__ == "__main__":
    unittest.main()
