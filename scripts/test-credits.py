"""Offline regression checks for the catalogue and its generated acknowledgement tables."""
from pathlib import Path
import runpy
import unittest

ROOT = Path(__file__).resolve().parents[1]
TOOL = runpy.run_path(str(ROOT / "scripts/check-nchess-rights"))
CATALOG = TOOL["CATALOG"]


class CreditsTest(unittest.TestCase):
    def setUp(self):
        self.files = {p.relative_to(ROOT).as_posix() for folder in ("licenses", "src/main/resources")
                      for p in (ROOT / folder).rglob("*") if p.is_file()}
        self.files.add("LICENSE.md")
        self.changes = {}

    def read(self, path):
        return self.changes.get(path) or (ROOT / path).read_text(encoding="utf-8")

    def render(self):
        return TOOL["credits"](self.read, self.files)

    def test_exact_document_and_stable_manual_notices(self):
        self.assertEqual(self.render(), self.read(TOOL["NOTICES"]))
        self.changes[CATALOG] = self.read(CATALOG).replace("The Java runtime", "Our Java runtime")
        self.assertNotEqual(self.render(), self.read(TOOL["NOTICES"]))
        self.assertIn("This software is based in part on the work of the Independent JPEG Group.", self.render())

    def test_new_and_changed_maven_dependencies(self):
        pom = self.read("pom.xml")
        for changed in (pom.replace("<dependencies>", """<dependencies><dependency>
                <groupId>example</groupId><artifactId>new</artifactId><version>1</version></dependency>""", 1),
                        pom.replace("<javafx.version>", "<javafx.version>9")):
            self.changes["pom.xml"] = changed
            with self.assertRaisesRegex(SystemExit, "missing or stale credit"):
                self.render()

    def test_missing_and_duplicate_entries(self):
        data = self.read(CATALOG)
        row = next(line for line in data.splitlines(True) if line.startswith("tablebase\t"))
        for changed in (data.replace(row, ""), data + row, data.replace("https://openjdk.org/", "file:///etc"),
                        data.replace("The Java runtime executes NChess. See the individual module notices for exceptions and additional terms.", "")):
            self.changes[CATALOG] = changed
            with self.assertRaises(SystemExit):
                self.render()

    def test_uncredited_assets_and_licenses(self):
        for name in ("licenses/another-license.txt", "src/main/resources/de/neitzel/nchess/new.book"):
            self.files.add(name)
            with self.assertRaisesRegex(SystemExit, "uncredited"):
                self.render()
            self.files.remove(name)
        self.files.remove("licenses/CC0-1.0.txt")
        with self.assertRaisesRegex(SystemExit, "missing license"):
            self.render()


if __name__ == "__main__":
    unittest.main()
