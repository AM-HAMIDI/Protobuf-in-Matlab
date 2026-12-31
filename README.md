_In the Name of God_

# Protobuf in MATLAB

Use [Protocol Buffers](https://protobuf.dev/) from MATLAB. Point the build script at a folder of `.proto` files and get Java classes plus a `ProtoBuilder` facade that MATLAB can call directly. Works on Linux and Windows.

```matlab
builder = example.animal.ProtoBuilder.AnimalBuilder();
builder.setName('horse').setAge(20);
animal = builder.build();

copy = example.animal.ProtoBuilder.parseAnimalFrom(animal.toByteArray());
```

## Why

`protoc` has no MATLAB output, but MATLAB can call Java. The generated Java API is awkward to reach from MATLAB because messages and enums are nested inside other classes. This tool generates one top-level `ProtoBuilder` class per Java package that exposes every message and enum as static methods.

## How it works

```text
.proto files ──protoc──▶ Java sources ──javac──▶ classes
                                                    │
                                   WrapperGenerator (reflection)
                                                    │
                                                    ▼
                          ProtoBuilder.java ──javac──▶ MATLAB javaaddpath
```

## Prerequisites

- MATLAB with Java support
- A JDK (`java` and `javac`)
- The `protoc` compiler on your `PATH`
- The matching `protobuf-java` JAR from [Maven Central](https://central.sonatype.com/artifact/com.google.protobuf/protobuf-java)

The JAR version must match `protoc`. For example, `protoc` 21.12 pairs with `protobuf-java-3.21.12.jar`, and `protoc` 32.0 pairs with `protobuf-java-4.32.0.jar`.

## Quick start

Download the JAR into the repository root, then build the example.

**Linux**

```bash
./scripts/build.sh protobuf-java-3.21.12.jar examples/protos
```

**Windows**

```bat
scripts\build.bat protobuf-java-3.21.12.jar examples\protos
```

Then run [`examples/demo.m`](examples/demo.m) in MATLAB from the repository root.

### Build options

```text
build.sh  <protobuf-java-jar> <proto-dir> [output-dir]
build.bat <protobuf-java-jar> <proto-dir> [output-dir]
```

- `.proto` files are found recursively under `<proto-dir>`, which is also the import root.
- `output-dir` defaults to `build`. Compiled classes go to `output-dir/classes`.
- Classes target Java 8 by default. Set `JAVA_RELEASE` to change this.
- Run the build again after changing any `.proto` file.
- `clean.sh [output-dir]` or `clean.bat [output-dir]` removes the output.

## Using it in MATLAB

Add both the protobuf JAR and the compiled classes to the Java class path:

```matlab
javaaddpath({'/path/to/protobuf-java-3.21.12.jar', '/path/to/build/classes'});
```

The Java package comes from `option java_package`, or from the proto `package` if that option is absent.

### Generated methods

For each message `M`:

| Method | Returns |
| --- | --- |
| `MBuilder()` | A new builder |
| `getDefaultMInstance()` | The default instance |
| `parseMFrom(bytes)` | A message parsed from a byte array |
| `parseMFrom(filePath)` | A message parsed from a file |
| `parseMDelimitedFrom(filePath)` | The first length-delimited message in a file |

For each enum `E`:

| Method | Returns |
| --- | --- |
| `getE_VALUE()` | The enum constant |
| `getENumber(value)` | Its numeric value |
| `getEFromNumber(number)` | The constant for a number, or empty if there is none |

Nested types are exposed by their own name. If two types in a package share a name, both are qualified by their parent messages, for example `Cat_ToyBuilder()` and `Dog_ToyBuilder()`.

To write a message to a file:

```matlab
stream = java.io.FileOutputStream('animal.bin');
animal.writeTo(stream);
stream.close();
```

## Project structure

```text
src/WrapperGenerator.java   Generates the ProtoBuilder classes
scripts/                    Build and clean scripts for Linux and Windows
examples/                   Sample .proto file and MATLAB script
tests/                      End-to-end smoke test
```

## Tests

The smoke test builds the test protos and calls the generated wrappers from Java. It does not require MATLAB.

```bash
./tests/run_tests.sh protobuf-java-3.21.12.jar
```

```bat
tests\run_tests.bat protobuf-java-3.21.12.jar
```

GitHub Actions runs it on Linux and Windows.

## Troubleshooting

| Problem | What to check |
| --- | --- |
| `protoc` or `javac` not found | Its `bin` directory is on your `PATH` |
| Errors while compiling the protobuf classes | The JAR version matches `protoc` |
| MATLAB cannot find `ProtoBuilder` | `javaaddpath` points to `build/classes`, not `build` |
| MATLAB reports a protobuf version or method error | MATLAB may be loading its own older protobuf JAR first; put yours at the start of the [static class path](https://www.mathworks.com/help/matlab/matlab_external/static-path.html) |
| Changes are not picked up | Restart MATLAB after rebuilding |
