#!/usr/bin/env bash
# Regenerate the committed sample output in examples/generated.
set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "Usage: $0 <protobuf-java-jar>" >&2
  exit 2
fi

jar=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

./scripts/build.sh "$jar" examples/protos "$work"
rm -rf examples/generated
cp -r "$work/generated" examples/generated
