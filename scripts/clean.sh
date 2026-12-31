#!/usr/bin/env bash
# Remove the output of build.sh.
set -euo pipefail

out_dir=${1:-build}

if [ ! -f "$out_dir/.protobuf-matlab-build" ]; then
  echo "Nothing to clean: $out_dir was not created by build.sh."
  exit 0
fi
rm -rf "$out_dir/generated" "$out_dir/classes" "$out_dir/tool" "$out_dir/.protobuf-matlab-build"
rmdir "$out_dir" 2>/dev/null || true
echo "Cleaned $out_dir"
