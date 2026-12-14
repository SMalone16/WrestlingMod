#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
libs=${1:?Pass the libraries folder from Paper 1.21.11}
cp=$(find -L "$libs" -name '*.jar' -print | paste -sd: -)
mkdir -p build dist
out=$(mktemp -d build/classes.XXXXXX)
if [[ -n ${ECJ:-} ]]; then
  java -jar "$ECJ" -21 -proc:none -cp "$cp" -d "$out" src/club/*.java
else
  javac --release 21 -proc:none -cp "$cp" -d "$out" src/club/*.java
fi
java -ea -cp "$out" club.Check
rm "$out"/club/Check*.class
cp plugin.yml "$out"
rm -f dist/WrestlingMod.jar
(cd "$out" && zip -q -r ../../dist/WrestlingMod.jar .)
