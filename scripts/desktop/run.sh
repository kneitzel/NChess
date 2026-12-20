#!/bin/sh
# Run only on a disposable Linux display. The app directory contains the
# project and dependency JARs plus fx/ from a matching package build.
set -eu
app=${NCHESS_APP:-target/jpackage-input}
test -d "$app/fx"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac --module-path "$app/fx" --add-modules javafx.controls -cp "$app/*" -d "$out" scripts/desktop/*.java
case "$1" in
    offline|localCopy)
        # Fail closed unless the process is in a network-isolated Linux namespace.
        test "$(ls /sys/class/net)" = lo
        trace=true ;;
    *) trace=false ;;
esac
run_probe() {
    timeout 60s xvfb-run -a -s '-screen 0 1440x1000x24' "$@" java -Duser.home="$out" -Dnchess.dataDir="$out/data" \
    --module-path "$app/fx" --add-modules javafx.controls --enable-native-access=javafx.graphics \
    -cp "$out:$app/*" de.neitzel.nchess.DesktopProbe "$scenario"
}
scenario=$1
case "$scenario" in
    opening|saving)
        java --module-path "$app/fx" --add-modules javafx.controls -cp "$out:$app/*" \
            de.neitzel.nchess.ChooserFixture "$out" MainView ;;
    identities)
        java --module-path "$app/fx" --add-modules javafx.controls -cp "$out:$app/*" \
            de.neitzel.nchess.ChooserFixture "$out" SearchDialog ;;
esac
if "$trace"; then
    run_probe "${STRACE:-strace}" -f -qq -s 128 -o "$out/trace" -e trace=connect,sendto,sendmsg,sendmmsg
    # The only IP destination in the entire process must be the blocked control.
    grep 'sa_family=AF_INET' "$out/trace" > "$out/ip"
    grep -q 'connect(.*192.0.2.1.*ENETUNREACH' "$out/ip"
    test "$(wc -l < "$out/ip")" -eq 1
    echo 'Blocked control detected. No further IPv4 or IPv6 destinations.'
else
    run_probe
fi
