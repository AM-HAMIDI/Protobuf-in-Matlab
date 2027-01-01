#!/usr/bin/env bash
# Build dist/protobuf-matlab.zip: everything needed to use .proto files in MATLAB, with no
# JDK, protoc or download on the user's machine. Needs a JDK, curl, zip and unzip.
set -euo pipefail

PROTOBUF=3.25.9
# Eclipse compiler. 3.26.0 is the last version that runs on Java 8, which MATLAB ships.
ECJ=3.26.0

root=$(cd "$(dirname "$0")/.." && pwd)
downloads="$root/build/downloads"
maven=https://repo1.maven.org/maven2
protobuf_maven="$maven/com/google/protobuf"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

# fetch <file> <sha256> <url>
fetch() {
  if ! echo "$2  $downloads/$1" | sha256sum --check --status 2>/dev/null; then
    curl -fsSL --retry 3 -o "$downloads/$1" "$3"
    echo "$2  $downloads/$1" | sha256sum --check --quiet
  fi
}
fetch_protoc() {
  fetch "protoc-$PROTOBUF-$1.exe" "$2" "$protobuf_maven/protoc/$PROTOBUF/protoc-$PROTOBUF-$1.exe"
}

echo "==> Downloading dependencies"
mkdir -p "$downloads"
fetch_protoc linux-x86_64 277c8548ead748ac3e600d3b860f114d36a1311dff29568cd95115ad65f59e2f
fetch_protoc osx-aarch_64 6db6172ef2ab95972707537c9deb26b024594654232f266d0952ec8e922b02b0
fetch_protoc osx-x86_64 6b50ae43955d195e5bdd15e03ae93866d3b578d4b44f4867b65300c4a041a37c
fetch_protoc windows-x86_64 614f1fa619853cd8aa05817bd6b97eb03dd96d4bdbb79561fa8ae005e44d3973
fetch "protobuf-java-$PROTOBUF.jar" df18b719cd0c5a11e569013216cc9de47a0a954adeede685c0f98ce4c42d4d1a \
  "$protobuf_maven/protobuf-java/$PROTOBUF/protobuf-java-$PROTOBUF.jar"
fetch "ecj-$ECJ.jar" ac0ba5876eaf7ebb47749a0d1be179c51f194b9dd0b875d1c09e1b530f5a2db5 \
  "$maven/org/eclipse/jdt/ecj/$ECJ/ecj-$ECJ.jar"
fetch "protobuf-LICENSE" 6e5e117324afd944dcf67f36cf329843bc1a92229a8cd9bb573d7a83130fea7d \
  "https://raw.githubusercontent.com/protocolbuffers/protobuf/v25.9/LICENSE"

echo "==> Building protobuf-matlab.jar"
runtime="$downloads/protobuf-java-$PROTOBUF.jar"
javac_flags=(--release 8 -Xlint:-options -encoding UTF-8)
mkdir "$work/runtime" "$work/tool"
(cd "$work/runtime" && unzip -q "$runtime")
javac "${javac_flags[@]}" -d "$work/tool" "$root"/src/protobufmatlab/tool/*.java
javac "${javac_flags[@]}" -cp "$runtime" -d "$work/runtime" "$root/src/WrapperGenerator.java"
java -cp "$work/tool" protobufmatlab.tool.Relocator "$work/runtime"
mv "$work/runtime/com/google/protobuf" "$work/tool/protobufmatlab/runtime"
mv "$work/tool/protobufmatlab/runtime"/* "$work/tool/protobufmatlab/"
rmdir "$work/tool/protobufmatlab/runtime"
mv "$work"/runtime/WrapperGenerator*.class "$work/tool/"

package="$work/protobuf-matlab"
mkdir -p "$package/lib" "$package/protoc" "$package/examples"
jar cfe "$package/lib/protobuf-matlab.jar" protobufmatlab.tool.ProtoBuild -C "$work/tool" .

echo "==> Assembling the package"
cp "$downloads/ecj-$ECJ.jar" "$package/lib/ecj.jar"
for platform in linux-x86_64 osx-aarch_64 osx-x86_64 windows-x86_64; do
  cp "$downloads/protoc-$PROTOBUF-$platform.exe" "$package/protoc/$platform.exe"
  chmod 755 "$package/protoc/$platform.exe"
done
mkdir "$package/include"
cp -r "$work/runtime/google" "$package/include/google"
cp "$root"/matlab/*.m "$package/"
cp -r "$root/examples/protos" "$package/examples/protos"
cp "$root/LICENSE" "$package/LICENSE"
{
  echo "This package includes the following third-party software."
  echo
  echo "1. Eclipse Compiler for Java $ECJ (lib/ecj.jar), unmodified"
  echo "   Licensed under the Eclipse Public License 2.0: https://www.eclipse.org/legal/epl-2.0/"
  echo "   Source: $maven/org/eclipse/jdt/ecj/$ECJ/ecj-$ECJ-sources.jar"
  echo
  echo "2. Protocol Buffers $PROTOBUF (protoc/, include/ and the runtime in lib/protobuf-matlab.jar)"
  echo "   Source: https://github.com/protocolbuffers/protobuf/tree/v25.9"
  echo "   Modified: the Java package com.google.protobuf is renamed to protobufmatlab."
  echo
  cat "$downloads/protobuf-LICENSE"
} > "$package/THIRD_PARTY_LICENSES.txt"

mkdir -p "$root/dist"
rm -f "$root/dist/protobuf-matlab.zip"
(cd "$work" && zip -qr "$root/dist/protobuf-matlab.zip" protobuf-matlab)
echo "Created $root/dist/protobuf-matlab.zip"
