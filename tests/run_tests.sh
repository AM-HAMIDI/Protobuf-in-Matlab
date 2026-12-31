#!/usr/bin/env bash
# Build the test protos and run the smoke test.
set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "Usage: $0 <protobuf-java-jar>" >&2
  exit 2
fi

jar=$1
root="$(cd "$(dirname "$0")/.." && pwd)"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

"$root/scripts/build.sh" "$jar" "$root/tests/protos" "$work/build"
javac -cp "$jar:$work/build/classes" -d "$work/test" "$root/tests/WrapperSmokeTest.java"
java -cp "$jar:$work/build/classes:$work/test" WrapperSmokeTest
