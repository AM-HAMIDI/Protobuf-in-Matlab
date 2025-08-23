#!/bin/bash

set -e  # Exit on any error

# Check argument
if [ "$#" -ne 2 ]; then
  echo "Usage: $0 <protobuf-java-jar> <protos_directory>"
  echo "Example: $0 protobuf-java-3.21.12.jar protoDir"
  exit 1
fi

PROTO_JAR=$1
PROTO_DIR=$2
OUT_DIR="."

echo "Using protoDir: $PROTO_DIR"
echo "Using protobuf jar: $PROTO_JAR"
echo "Output directory: $OUT_DIR"

# Step 1 : Compiling all .proto files
echo "Compiling .proto files..."
protoc -I="$PROTO_DIR" --java_out="$OUT_DIR" "$PROTO_DIR"/*.proto

# Step 2: Extract all unique package names
# echo "Extracting unique packages..."
# PACKAGES=$(grep "^package " "$PROTO_DIR"/*.proto | awk '{print $2}' | sed 's/;//' | sort -u)

# Step 2: Extract all unique java_package names
echo "Extracting unique java_package options..."
PACKAGES=$(grep "^option java_package" "$PROTO_DIR"/*.proto | \
           sed -E 's/^.*option java_package = "([^"]+)".*$/\1/' | \
           sort -u)

echo "Found packages list:"
echo "$PACKAGES"
echo

# Step 3: Compile all generated Java files
echo "Compiling generated Java files..."
javac -cp "$PROTO_JAR" $(find "$OUT_DIR" -name "*.java")

# Step 4: Compile WrapperGenerator.java
echo "Compiling WrapperGenerator.java..."
javac -cp "$PROTO_JAR:$OUT_DIR" WrapperGenerator.java

# # Step 5: Run WrapperGenerator for each package
# echo "Run WrapperGenerator code for each package seprately"
# # Remove \r just in case, then read packages into array
readarray -t PACKAGES_ARRAY <<< "$(echo "$PACKAGES" | tr -d '\r')"

for PKG in "${PACKAGES_ARRAY[@]}"; do
  PKG_DIR="$OUT_DIR/$PKG"
  if [ -d "$PKG_DIR" ]; then
    java -cp "$PROTO_JAR:$OUT_DIR" WrapperGenerator "$PKG_DIR"
  else
    echo "package $PKG_DIR doesn't exists"
  fi
done


# Step 6: Compile generated ProtoBuilder.java files
echo "Compiling generated ProtoBuilder.java files..."
for PKG in "${PACKAGES_ARRAY[@]}"; do
  PKG_DIR="$OUT_DIR/$PKG"  # Convert package to folder path
  if [ -f "$PKG_DIR/ProtoBuilder.java" ]; then
    echo "  → Compiling $PKG_DIR/ProtoBuilder.java"
    javac -cp "$PROTO_JAR:$OUT_DIR" "$PKG_DIR"/*.java
  else
    echo "  → No ProtoBuilder.java found in $PKG_DIR"
  fi
done


echo " Build completed successfully!"
