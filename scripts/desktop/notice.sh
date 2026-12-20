#!/bin/sh
# Exercise the packaged macOS runtime without modifying the image.
set -eu
image=${1:-target/app/NChess.app}/Contents
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac --module-path "$image/app/fx" --add-modules javafx.controls -cp "$image/app/*" \
    -d "$out" scripts/desktop/NoticeProbe.java
echo 'Premain-Class: de.neitzel.nchess.NoticeProbe' > "$out/manifest"
jar cfm "$out/agent.jar" "$out/manifest" -C "$out" de
JAVA_TOOL_OPTIONS="-javaagent:$out/agent.jar=$out/key -Duser.home=$out -Dnchess.dataDir=$out/data" \
    "$image/MacOS/NChess"
test -s "$out/key"
cat "$out/key"
