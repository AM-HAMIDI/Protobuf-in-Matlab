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
examples/protos/            Sample .proto files
examples/generated/         Java sources generated from them
examples/demo.m             MATLAB walkthrough
tests/                      Java and MATLAB/Octave tests
```

## Examples

| Input | Shows | Generated output |
| --- | --- | --- |
| [`animal.proto`](examples/protos/animal.proto) | Nested message and enum, `java_package` | [`ProtoBuilder.java`](examples/generated/example/animal/ProtoBuilder.java) |
| [`library.proto`](examples/protos/library.proto) | Repeated and map fields, `java_multiple_files` | [`ProtoBuilder.java`](examples/generated/example/library/ProtoBuilder.java) |

The samples were generated with `protoc` 21.12. To regenerate them, run `./scripts/update_examples.sh protobuf-java-3.21.12.jar`.

## Tests

None of these need a local MATLAB installation.

### Java smoke test

Builds the test protos and calls the generated wrappers from Java.

```bash
./tests/run_tests.sh protobuf-java-3.21.12.jar
```

```bat
tests\run_tests.bat protobuf-java-3.21.12.jar
```

### GNU Octave

Runs [`test_protobuf.m`](tests/matlab/test_protobuf.m) in [GNU Octave](https://octave.org/) inside Docker. The image needs about 6 GB of disk.

```bash
./scripts/test_octave.sh protobuf-java-3.21.12.jar
```

Octave is not MATLAB. In particular it cannot call `example.animal.ProtoBuilder.AnimalBuilder()` directly, so the test uses `javaMethod('AnimalBuilder', 'example.animal.ProtoBuilder')`, a form MATLAB also supports.

### MATLAB Online

[MATLAB Online](https://www.mathworks.com/products/matlab-online.html) runs in a browser and has a free basic tier with limited monthly hours. It has no `protoc`, so build locally and upload the result:

```bash
./scripts/package_matlab_online.sh protobuf-java-3.21.12.jar
```

Upload `matlab-online.zip`, then run in MATLAB Online:

```matlab
unzip('matlab-online.zip')
test_protobuf(fullfile(pwd, 'protobuf-java.jar'), fullfile(pwd, 'classes'))
```

### Continuous integration

GitHub Actions runs the Java test on Linux and Windows and the Octave test on Linux. It also runs the MATLAB test when the repository is public.

## Troubleshooting

| Problem | What to check |
| --- | --- |
| `protoc` or `javac` not found | Its `bin` directory is on your `PATH` |
| Errors while compiling the protobuf classes | The JAR version matches `protoc` |
| MATLAB cannot find `ProtoBuilder` | `javaaddpath` points to `build/classes`, not `build` |
| MATLAB reports a protobuf version or method error | MATLAB may be loading its own older protobuf JAR first; put yours at the start of the [static class path](https://www.mathworks.com/help/matlab/matlab_external/static-path.html) |
| Changes are not picked up | Restart MATLAB after rebuilding |
