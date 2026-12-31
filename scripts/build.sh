#!/usr/bin/env bash
# Compile .proto files into Java classes plus a MATLAB-friendly ProtoBuilder wrapper.
set -euo pipefail

if [ "$#" -lt 2 ] || [ "$#" -gt 3 ]; then
  echo "Usage: $0 <protobuf-java-jar> <proto-dir> [output-dir]" >&2
  echo "Example: $0 protobuf-java-3.21.12.jar examples/protos build" >&2
  exit 2
fi

jar=$1
proto_dir=$2
out_dir=${3:-build}
generator="$(cd "$(dirname "$0")/.." && pwd)/src/WrapperGenerator.java"
marker="$out_dir/.protobuf-matlab-build"

[ -f "$jar" ] || { echo "Error: protobuf JAR not found: $jar" >&2; exit 1; }
[ -d "$proto_dir" ] || { echo "Error: proto directory not found: $proto_dir" >&2; exit 1; }

protos=()
while IFS= read -r -d '' file; do
  protos+=("$file")
done < <(find "$proto_dir" -type f -name '*.proto' -print0)
[ "${#protos[@]}" -gt 0 ] || { echo "Error: no .proto files in $proto_dir" >&2; exit 1; }

# Only delete output that an earlier run of this script created.
if [ ! -f "$marker" ] && { [ -e "$out_dir/generated" ] || [ -e "$out_dir/classes" ]; }; then
  echo "Error: $out_dir already has 'generated' or 'classes' folders that this script did not create." >&2
  exit 1
fi
rm -rf "$out_dir/generated" "$out_dir/classes"
mkdir -p "$out_dir/generated" "$out_dir/classes" "$out_dir/tool"
touch "$marker"

# Target Java 8 so that older MATLAB releases can load the classes (override with JAVA_RELEASE).
javac_flags=(-encoding UTF-8)
release=${JAVA_RELEASE:-8}
if javac --release "$release" -version >/dev/null 2>&1; then
  javac_flags+=(--release "$release" -Xlint:-options)
fi

compile_generated() {
  local sources=()
  while IFS= read -r -d '' file; do
    sources+=("$file")
  done < <(find "$out_dir/generated" -type f -name "$1" -print0)
  javac "${javac_flags[@]}" -cp "$jar:$out_dir/classes" -d "$out_dir/classes" "${sources[@]}"
}

echo "==> Generating Java sources with protoc"
protoc -I="$proto_dir" --java_out="$out_dir/generated" "${protos[@]}"

echo "==> Compiling protobuf classes"
compile_generated '*.java'

echo "==> Generating ProtoBuilder wrappers"
javac "${javac_flags[@]}" -cp "$jar" -d "$out_dir/tool" "$generator"
java -cp "$jar:$out_dir/tool" WrapperGenerator "$out_dir/classes" "$out_dir/generated"

echo "==> Compiling ProtoBuilder wrappers"
compile_generated 'ProtoBuilder.java'

echo "Build complete. In MATLAB, run:"
echo "  javaaddpath({'$(cd "$(dirname "$jar")" && pwd)/$(basename "$jar")', '$(cd "$out_dir/classes" && pwd)'})"
