#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
if command -v javac >/dev/null 2>&1; then
  compile() { javac "$@"; }
else
  compile() { java -m jdk.compiler/com.sun.tools.javac.Main "$@"; }
fi
compile -encoding UTF-8 -d "$TMP" "$ROOT/app/src/main/java/com/harurhythm/app/RhythmTime.java" "$ROOT/checks/ReminderLogicCheck.java"
java -cp "$TMP" ReminderLogicCheck
