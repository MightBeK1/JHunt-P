#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
find src -name '*.java' > out/sources.txt
javac --release 17 -encoding UTF-8 -d out @out/sources.txt
if [ "${1:-}" = "--check" ]; then
  exec java -Djava.awt.headless=true -cp out jhunt.JHuntApp "$@"
fi
exec java -cp out jhunt.JHuntApp "$@"
