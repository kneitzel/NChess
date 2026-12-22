# Desktop regression checks

The checks use Java 25 with the packaged application JAR and platform dependencies. They do not change the app image. Start in the NChess root. Run the normal Maven package build first. On Linux, use a disposable profile with Xvfb, xauth, GNU timeout and no external network. The script starts a separate X server for every check. Do not run clipboard or input probes directly on a personal desktop.

```sh
set -e
for check in decisions menu overview offline dispatch german firstOriginal privacy clipboard localCopy bilingual \
    startPosition arrows reply empty intervals reschedule drawing leaveNotation invalidJump automatic manual clocks \
    layers fen lateImport identities staleHit opening saving
do
    sh scripts/desktop/run.sh "$check"
done
```

The default application directory is `target/jpackage-input`. Set `NCHESS_APP` to an equivalent directory with the matching JARs and the platform modules in `fx/`. The Linux ARM64 review used Temurin 25.0.5.1+2 and JavaFX 27.0.1.1. Each JVM receives a temporary home. The controlled UCI opponent runs only on the private Linux fixture.

- **Offline and copy** require a Linux network namespace with only loopback, for example Docker with `--network none`. Install strace in the test environment or set `STRACE` to its executable. The two tests require a blocked control and reject any other addressed IPv4 or IPv6 connect or send operation through process exit. This includes failed attempts. The temporary trace is discarded.
- **Timing** uses a monotonic clock and a 50 ms early, 350 ms late allowance for FX scheduling. The interruption checks wait through the cancelled deadline. The decisions scenario checks dismissal, commands, report refresh and independent clock behavior.
- **Choosers** use the JDK class file API to redirect only the native path selection in a temporary class copy. The search, file operations, error alerts and recovery controls run normally. The tests do not qualify native file navigation.
- **Packaged notices** run separately on macOS with `sh scripts/desktop/notice.sh` and `python3 -I scripts/test-credit-drift.py`. The first starts the real launcher with a temporary test agent and compares a module notice with the installed file. The second runs the catalogue controls and three isolated mutations.

See [About](../../docs/VERIFICATION.md#about-checks), [Replay](../../docs/VERIFICATION.md#replay-checks) and [checkpoints](../../docs/VERIFICATION.md#checkpoints-checks) for results. Packaged application acceptance uses the separate [platform checks](../../README.md#build-and-launch).

For native menus on a clean Windows, macOS or Linux desktop run
`python3 scripts/desktop/check-menu.py --disposable-desktop` after packaging.
Use `--app PATH` for a different matching package input. Both scenarios must
pass. See [permissions and observations](../../docs/OPERATIONS.md#check-an-installation).
