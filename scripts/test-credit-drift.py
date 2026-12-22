"""Independent checks for filtered resources, wrapper drift and installed legal references."""
import csv
from pathlib import Path
import runpy
import tempfile
import shutil
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[1]
TOOL = runpy.run_path(str(ROOT / "scripts/check-nchess-rights"))
CATALOG = TOOL["CATALOG"]
WRAPPER = ".mvn/wrapper/maven-wrapper.properties"
IMAGE = ROOT / "target/app/NChess.app/Contents"
RUNTIME = IMAGE / "runtime/Contents/Home"


def verify(root, runtime):
    """Check inputs that need an independent inventory or an installed runtime."""
    TOOL["working_credits"](root)
    filtered = root / "src/main/filtered"
    files = {path.relative_to(filtered).as_posix() for path in filtered.rglob("*") if path.is_file()}
    if files != {"nchess-build.properties"}:
        raise ValueError(f"filtered inventory changed {sorted(files)}")
    with (root / CATALOG).open(encoding="utf-8") as source:
        entries = list(csv.DictReader(source, delimiter="\t"))
    version = next(row["version"] for row in entries if row["id"] == "maven")
    versions = [line.partition("=")[2] for line in (root / WRAPPER).read_text().splitlines()
                if line.startswith("wrapperVersion=")]
    if versions != [version]:
        raise ValueError(f"wrapper version mismatch {versions}")
    for row in entries:
        for key in row["texts"].split(","):
            if key.startswith("legal/"):
                path = (runtime / key).resolve()
                if not path.is_relative_to((runtime / "legal").resolve()) or not path.is_file() or not path.read_bytes().strip():
                    raise ValueError(f"missing runtime document {key}")


# verifies: ABOUT-06/D
class DriftTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        for folder in ("licenses", "src/main/filtered", "src/main/resources"):
            shutil.copytree(ROOT / folder, self.root / folder)
        for name in (WRAPPER, "LICENSE.md", TOOL["NOTICES"], "pom.xml"):
            (self.root / name).parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / name, self.root / name)
        verify(self.root, RUNTIME)

    def test_image_matches_clean_source(self):
        with zipfile.ZipFile(next((IMAGE / "app").glob("nchess-*.jar"))) as jar:
            self.assertEqual((ROOT / CATALOG).read_bytes(), jar.read(CATALOG.removeprefix("src/main/resources/")))
            self.assertEqual((ROOT / TOOL["NOTICES"]).read_bytes(), jar.read("META-INF/" + TOOL["NOTICES"]))

    def test_filtered(self):
        (self.root / "src/main/filtered/unlisted.txt").write_text("synthetic")
        with self.assertRaisesRegex(ValueError, "filtered inventory changed.*unlisted.txt"):
            verify(self.root, RUNTIME)

    def test_wrapper(self):
        path = self.root / WRAPPER
        path.write_text(path.read_text().replace("wrapperVersion=", "wrapperVersion=999."))
        with self.assertRaisesRegex(ValueError, "wrapper version mismatch"):
            verify(self.root, RUNTIME)

    def test_runtime(self):
        path = self.root / CATALOG
        path.write_text(path.read_text().replace("legal/java.base/LICENSE", "legal/java.base/absent.txt", 1))
        TOOL["working_credits"](self.root, write=True)
        with self.assertRaisesRegex(ValueError, "missing runtime document legal/java.base/absent.txt"):
            verify(self.root, RUNTIME)


if __name__ == "__main__":
    unittest.main(verbosity=2)
