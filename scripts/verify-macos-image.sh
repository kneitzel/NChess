#!/bin/bash
# Verify a private review image, without modifying its files or the host's Homebrew.
set -euo pipefail
if [[ $# != 2 || ! -d "$1/Contents" || -e "$2" || -L "$2" ]]; then
    echo "Usage: $0 NChess.app NEW_OUTPUT_DIRECTORY" >&2
    exit 1
fi
image=$(cd "$1" && pwd -P)
mkdir "$2"
out=$(cd "$2" && pwd -P)
mkdir "$out/profile" "$out/native"
app="$out/NChess.app"
ditto "$image" "$app"
sandbox='(version 1)(allow default)(deny file-read* (subpath "/opt/homebrew") (subpath "/usr/local"))(deny network-outbound (remote tcp "*:*") (remote udp "*:*"))'
sentinel=/opt/homebrew/bin/brew
test -e "$sentinel" || sentinel=/usr/local/bin/brew
if test -e "$sentinel"; then
  if sandbox-exec -p "$sandbox" /bin/cat "$sentinel" >/dev/null 2>"$out/blocked.txt";then exit 2;fi
  grep -Ei 'operation not permitted|denied|nicht erlaubt' "$out/blocked.txt" || exit 3
fi
unzip -qq "$app"/Contents/app/fx/javafx-graphics-*-mac-aarch64.jar '*.dylib' -d "$out/native"
# LC_ID_DYLIB is a library's own identifier. Only inspect loads and search paths.
find "$app" "$out/native" -type f \( -name '*.dylib' -o -name NChess -o -name '*.jnilib' -o -name 'lib*.so' \) -exec otool -l '{}' + > "$out/commands.txt"
awk '$1 == "cmd" { cmd=$2 } ($1=="name" && cmd ~ /DYLIB$/ && cmd != "LC_ID_DYLIB") || ($1=="path" && cmd=="LC_RPATH") { print $2 }' "$out/commands.txt" > "$out/linked.txt"
test -s "$out/linked.txt"
if grep -Ev '^(@(rpath|loader_path|executable_path)(/|$)|/usr/lib/|/System/Library/)' "$out/linked.txt";then exit 4;fi
env -i HOME="$out/profile" PATH=/usr/bin:/bin:/usr/sbin:/sbin TMPDIR="${TMPDIR:-/tmp}" \
  /usr/bin/sandbox-exec -p "$sandbox" /usr/bin/env DYLD_PRINT_LIBRARIES=1 \
  JAVA_TOOL_OPTIONS="-Duser.home=$out/profile -Dnchess.dataDir=$out/profile/data" \
  "$app/Contents/MacOS/NChess" --smoke-test "--smoke-result=$out/result.txt" > "$out/launch.log" 2>&1 || { tail -20 "$out/launch.log";exit 5; }
grep -q 'NChess offline check passed' "$out/result.txt"
grep -q 'dyld\[' "$out/launch.log"
if grep -E '/opt/homebrew/|/usr/local/' "$out/launch.log";then exit 6;fi
cat "$out/result.txt"
