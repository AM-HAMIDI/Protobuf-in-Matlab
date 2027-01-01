_In the Name of God_

# Protobuf in MATLAB

Use [Protocol Buffers](https://protobuf.dev/) from MATLAB. Point one command at a folder of `.proto` files and get Java classes plus a `ProtoBuilder` facade that MATLAB can call directly. Works on Linux and Windows.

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

## Install and use the package

`protobuf-matlab.zip` contains everything: `protoc`, a Java compiler and the protobuf runtime. You need only MATLAB with Java support, on 64-bit Linux, Windows or macOS (not tested on macOS yet). No JDK, no `protoc` and no internet access.

1. Download `protobuf-matlab.zip` from the [latest release](https://github.com/AM-HAMIDI/Protobuf-in-Matlab/releases/latest) and unzip it where you want to keep it.
2. In MATLAB, open that folder and install it once:

   ```matlab
   install_protobuf
   ```

3. From any folder, load your `.proto` files with one command:

   ```matlab
   protobuf_load('my_protos')
   ```

It prints the names of the `ProtoBuilder` classes you can now use. See [Using it in MATLAB](#using-it-in-matlab) for their methods, or run `protobuf_demo`.

- Run `protobuf_load` once per MATLAB session, before creating messages: changing the Java class path clears Java and global variables. Unchanged files are not compiled again.
- After editing a `.proto` file, run `clear variables` and then `protobuf_load` again. MATLAB cannot replace classes while a variable, including `ans`, still uses them.
- Output goes to `protobuf_build` in the current folder. Pass a second argument to choose another folder.
- Google's own types, such as `Timestamp`, are in the Java package `protobufmatlab` instead of `com.google.protobuf`. Some MATLAB releases, such as R2020a, ship their own protobuf that `javaaddpath` cannot override, and the private name avoids that conflict.

To build the zip from this repository, run `./scripts/package.sh` on Linux with a JDK installed. It is written to `dist/`.

The rest of this page describes the build scripts, for use with your own `protoc` and protobuf version.

## Build script prerequisites

- MATLAB with Java support
- A JDK (`java` and `javac`)
- The `protoc` compiler on your `PATH`
- The matching `protobuf-java` JAR from [Maven Central](https://central.sonatype.com/artifact/com.google.protobuf/protobuf-java)

The JAR version must match `protoc`. For example, `protoc` 21.12 pairs with `protobuf-java-3.21.12.jar`, and `protoc` 32.0 pairs with `protobuf-java-4.32.0.jar`.

## Build script quick start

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

`protobuf_load` sets up the Java class path for you. With the build scripts, add both the protobuf JAR and the compiled classes yourself:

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
src/protobufmatlab/tool/    Builds protos inside the JVM of MATLAB, for the package
matlab/                     The commands in the package
scripts/                    Build, clean and packaging scripts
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

### Package test

Builds the zip and uses it with an old protobuf on the class path, as in MATLAB. Add `--octave` to run the `.m` files in Octave through Docker.

```bash
./scripts/package.sh
./tests/test_package.sh
./tests/test_package.sh --octave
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

GitHub Actions runs the Java and package tests on Linux and Windows and the Octave tests on Linux. It also runs the MATLAB tests when the repository is public.

## Troubleshooting

| Problem | What to check |
| --- | --- |
| `GeneratedMessageV3` or `NoSuchMethodError` errors | Some MATLAB releases, such as R2020a, load their own older protobuf first; use the package, which avoids this |
| `protoc` or `javac` not found | Its `bin` directory is on your `PATH` |
| Errors while compiling the protobuf classes | The JAR version matches `protoc` |
| MATLAB cannot find `ProtoBuilder` | `javaaddpath` points to `build/classes`, not `build` |
| MATLAB reports a protobuf version or method error | MATLAB may be loading its own older protobuf JAR first; put yours at the start of the [static class path](https://www.mathworks.com/help/matlab/matlab_external/static-path.html) |
| Changes are not picked up | Restart MATLAB after rebuilding |

## License

[MIT](LICENSE). The zip also contains Protocol Buffers (BSD 3-Clause) and the Eclipse Compiler for Java (EPL 2.0); their notices are in `THIRD_PARTY_LICENSES.txt`.
