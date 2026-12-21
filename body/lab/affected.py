"""Which lab tests does a change concern? Used by `lab.py changed`.

Java files name their test in a comment ("B2.6", or the whole ability "B4"). Scenes belong to their own file.
Shared files with many numbers (Api.java) only count with the changed lines. Everything else gets SMOKE.
"""
from __future__ import annotations

import re
import subprocess
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
NUMBER = re.compile(r"\b([UBEM]\d+)(\.\d+)?\b")
SHARED = 3  # more numbers than this in one file: only the changed lines count
SMOKE = ("U1.2", "B2.2", "B15.3")  # eat, come here, fetch and deliver
OWNERS = {"Bow": ("M1.2", "M1.3"), "Crystals": ("E9.3", "E9.4"), "Protect": ("B19.2",), "Shield": ("U1.2", "U3.2"),
          "Trees": ("B4.2",), "Wounded": ("U2.3",), "PlanCheck": ("B22.2", "B22.3")}  # files without a number


def mentioned(text: str, checks: list[str]) -> set[str]:
    """Labortests im Text. Nur ohne direkten Treffer zaehlt die ganze Faehigkeit (B4 oder T1-Nummer B14.1)."""
    found = [(match[1], match[0]) for match in NUMBER.finditer(text)]
    direct = {number for _, number in found if number in checks}
    return direct or {check for check in checks if check.split(".")[0] in {group for group, _ in found}}


def concerned(path: str, text: str, diff: str, modules: dict[str, str]) -> set[str]:
    """modules: Labortest -> Datei mit seinen Szenen."""
    checks, file = list(modules), Path(path)
    if path.startswith("body/lab/") and file.suffix == ".py":
        own = {check for check, module in modules.items() if module == file.stem}
        return own or (set(SMOKE) if file.stem in ("world", "kai") else set())
    if path.startswith("body/src/main/"):
        if file.stem in OWNERS:
            return set(OWNERS[file.stem])
        found = mentioned(text, checks)
        # Geteilt ist eine Datei mit vielen Nummern, nicht eine Faehigkeit mit vielen Labortests (B4 hat vier).
        if len({match[0] for match in NUMBER.finditer(text)}) > SHARED:
            found = mentioned(diff, checks)
        return found or set(SMOKE)
    if path.startswith("brain/") and file.suffix == ".py" and not file.name.startswith("test_"):
        return set(SMOKE)
    if path.startswith("body/") and file.name in ("build.gradle", "gradle.properties", "settings.gradle"):
        return set(SMOKE)
    return set()


def git(*args: str) -> str:
    return subprocess.run(["git", *args], cwd=REPO, check=True, capture_output=True, text=True).stdout


def affected(base: str, modules: dict[str, str]) -> list[str]:
    paths = git("diff", "--name-only", base).splitlines()
    paths += git("ls-files", "--others", "--exclude-standard", "--", "body", "brain").splitlines()
    chosen: set[str] = set()
    for path in sorted(set(paths)):
        file = REPO / path
        text = file.read_text(encoding="utf-8", errors="replace") if file.is_file() else ""
        diff = "\n".join(line for line in git("diff", base, "--", path).splitlines() if not line.startswith("@@"))
        chosen |= concerned(path, text, diff, modules)
    return [check for check in modules if check in chosen]
