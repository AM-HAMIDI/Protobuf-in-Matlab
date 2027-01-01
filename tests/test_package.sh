#!/usr/bin/env bash
# Test dist/protobuf-matlab.zip from Java, and in GNU Octave when --octave is given.
set -euo pipefail

root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
chmod 755 "$work"
unzip -q "$root/dist/protobuf-matlab.zip" -d "$work"
chmod a-x "$work"/protobuf-matlab/protoc/* # as after unzip in MATLAB

if [ "${1:-}" = --octave ]; then
  # No network, a read-only package, and no JDK tools: only what the package ships.
  docker run --rm --network none --user "$(id -u):$(id -g)" -e HOME=/tmp -w /tmp \
    -v "$work/protobuf-matlab:/package:ro" -v "$root/tests/matlab:/tests:ro" \
    "${OCTAVE_IMAGE:-gnuoctave/octave:9.4.0}" octave --no-gui --quiet --eval \
    "run('/package/install_protobuf.m'); addpath('/tests'); test_package('/package')"
  exit
fi

# Protobuf 3.5.0 on the class path stands in for the old copy that MATLAB ships.
old="$root/build/downloads/protobuf-java-3.5.0.jar"
[ -f "$old" ] || curl -fsSL --retry 3 -o "$old" \
  https://repo1.maven.org/maven2/com/google/protobuf/protobuf-java/3.5.0/protobuf-java-3.5.0.jar
javac -d "$work/test" "$root/tests/PackageTest.java"
java -cp "$work/test:$old" PackageTest "$work/protobuf-matlab"
