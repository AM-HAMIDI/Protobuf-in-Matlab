#!/usr/bin/env bash
# Build the examples and run the MATLAB test in GNU Octave through Docker.
# Octave is free and much smaller than MATLAB, but it is not MATLAB itself.
set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "Usage: $0 <protobuf-java-jar>" >&2
  exit 2
fi

jar=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
root=$(cd "$(dirname "$0")/.." && pwd)
image=${OCTAVE_IMAGE:-gnuoctave/octave:9.4.0}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

"$root/scripts/build.sh" "$jar" "$root/examples/protos" "$work/build"
chmod 755 "$work"

docker run --rm --network none --user "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$jar:/work/protobuf-java.jar:ro" \
  -v "$work/build/classes:/work/classes:ro" \
  -v "$root/tests/matlab:/work/tests:ro" \
  "$image" octave --no-gui --quiet --eval \
  "addpath('/work/tests'); test_protobuf('/work/protobuf-java.jar', '/work/classes')"
