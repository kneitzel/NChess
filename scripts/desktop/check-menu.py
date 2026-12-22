"""Run native menu checks on a reserved desktop with a freshly packaged NChess."""
import argparse
import os
from pathlib import Path
import platform
import subprocess
import tempfile

root = Path(__file__).resolve().parents[2]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--disposable-desktop", action="store_true", required=True)
parser.add_argument("--app", type=Path, default=root / "target/jpackage-input")
args = parser.parse_args()
app = args.app.resolve(strict=True)
fx = app / "fx"
with tempfile.TemporaryDirectory() as work:
    modules = ["--module-path", str(fx), "--add-modules", "javafx.controls"]
    jars = str(app / "*")
    subprocess.run(["javac", "-encoding", "UTF-8", *modules, "-cp", jars, "-d", work,
                    *sorted(Path(__file__).parent.glob("*.java"))], check=True, timeout=90)
    for scenario in ("decisions", "menu"):
        print(platform.system(), platform.machine(), scenario, flush=True)
        subprocess.run(["java", *modules, "--enable-native-access=javafx.graphics",
                        f"-Duser.home={work}", f"-Dnchess.dataDir={work}/data", "-cp",
                        os.pathsep.join((work, jars)), "de.neitzel.nchess.DesktopProbe", scenario],
                       check=True, timeout=60)
