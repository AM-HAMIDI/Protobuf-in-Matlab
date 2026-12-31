#!/usr/bin/env bash
# Bundle everything MATLAB Online needs into one zip. MATLAB Online has no protoc,
# so the classes are built here and uploaded.
set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "Usage: $0 <protobuf-java-jar>" >&2
  exit 2
fi

jar=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
root=$(cd "$(dirname "$0")/.." && pwd)
output="$PWD/matlab-online.zip"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

"$root/scripts/build.sh" "$jar" "$root/examples/protos" "$work/build"

mkdir "$work/bundle"
cp "$jar" "$work/bundle/protobuf-java.jar"
cp -r "$work/build/classes" "$work/bundle/classes"
cp "$root/tests/matlab/test_protobuf.m" "$work/bundle/"
rm -f "$output"
(cd "$work/bundle" && zip -qr "$output" .)

echo "Created $output"
echo "Upload it to MATLAB Online, then run:"
echo "  unzip('matlab-online.zip')"
echo "  test_protobuf(fullfile(pwd, 'protobuf-java.jar'), fullfile(pwd, 'classes'))"
