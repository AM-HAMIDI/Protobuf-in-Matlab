# Protobuf in MATLAB

Cross-platform tooling for using [Protocol Buffers](https://protobuf.dev/) generated Java classes from MATLAB on Linux and Windows.

This project automates the following workflow:

1. Compile `.proto` files into Java classes with `protoc`.
2. Compile the generated Java sources with `javac`.
3. Inspect the generated protobuf classes with Java reflection and protobuf descriptors.
4. Generate a `ProtoBuilder.java` convenience wrapper for MATLAB.
5. Load the compiled classes into MATLAB with `javaaddpath`.

The generated wrapper exposes convenient MATLAB-compatible methods for creating, serializing, and parsing protobuf messages.

## Features

- Linux setup through Bash.
- Windows setup through Batch.
- Automatic Java source generation from `.proto` files.
- Support for protobuf messages, nested messages, and enums.
- Parsing from byte arrays and files.
- Support for length-delimited file parsing.
- Access to default protobuf message instances.
- MATLAB integration through the Java class path.

## Repository layout

```text
Linux/
  Core/
    WrapperGenerator.java  # Generates ProtoBuilder.java
    setUp.sh                # Linux build and generation script
  Dependencies/             # Optional local dependency files
  Documents/                # Linux documentation
  Tools/                    # Cleanup utilities

Windows/
  Core/
    WrapperGenerator.java  # Generates ProtoBuilder.java
    setUp.bat               # Windows build and generation script
  Dependenices/             # Optional local dependency files
  Documents/                # Windows documentation
  Tools/                    # Cleanup utilities
```

## Prerequisites

Install the following tools before running the setup scripts:

- MATLAB with Java support enabled.
- A JDK that provides both `java` and `javac`.
- Protocol Buffers compiler (`protoc`).
- The Java protobuf runtime JAR, named here as `protobuf-java-VERSION.jar`.

The `protoc` version and the `protobuf-java` JAR version should match. You can verify the compiler installation with:

```bash
protoc --version
java -version
javac -version
```

Download the Java protobuf runtime from the official protobuf releases or Maven Central. The repository also contains dependency folders under the platform-specific directories.

## Input requirements

Place your `.proto` files in a directory, for example:

```text
protoDir/
  animal.proto
```

Each protobuf file should define a Java package. Add a `java_package` option if one is not already present:

```proto
syntax = "proto3";

option java_package = "example.animal";

message Animal {
  string name = 1;
  int32 age = 2;

  message Lion {
    int32 speed = 1;
  }
}
```

Use a package name that does not conflict with a message name or the `.proto` file name.

## Linux setup

From the Linux core directory, run:

```bash
cd Linux/Core
chmod +x setUp.sh
./setUp.sh protobuf-java-3.21.12.jar ../../protoDir
```

The script performs these steps:

1. Runs `protoc --java_out` for the input `.proto` files.
2. Finds the configured `java_package` values.
3. Compiles the generated Java files.
4. Compiles `WrapperGenerator.java`.
5. Generates a `ProtoBuilder.java` file for each package.
6. Compiles the generated wrapper classes.

The script expects exactly two arguments:

```text
./setUp.sh <protobuf-java-jar> <protos-directory>
```

## Windows setup

From the Windows core directory, run:

```bat
cd Windows\Core
setUp.bat protobuf-java-3.21.12.jar ..\..\protoDir
```

The script expects:

```text
setUp.bat <protobuf-java-jar> <protos-directory>
```

It performs the same generation and compilation workflow as the Linux script using Windows command-line tools.

## Using the generated classes in MATLAB

After setup completes, add the setup directory to MATLAB's Java class path:

```matlab
javaaddpath('C:\absolute\path\to\your\setup\directory');
```

On Linux:

```matlab
javaaddpath('/absolute/path/to/your/setup/directory');
```

For the example package `example.animal`, create and populate a message as follows:

```matlab
builder = example.animal.ProtoBuilder.AnimalBuilder();
builder.setName('horse');
builder.setAge(20);

animal = builder.build();
```

The generated message is immutable after `build()`; use the builder to set fields before building the message.

## Serialization and parsing

### Serialize to a byte array

```matlab
bytes = animal.toByteArray();
```

### Serialize to a file

```matlab
fos = java.io.FileOutputStream('animal.bin');
animal.writeTo(fos);
fos.close();
```

### Parse from a byte array

```matlab
animalFromBytes = example.animal.ProtoBuilder.parseAnimalFrom(bytes);
```

### Parse from a file

```matlab
animalFromFile = example.animal.ProtoBuilder.parseAnimalFrom('animal.bin');
```

### Get a default instance

```matlab
defaultAnimal = example.animal.ProtoBuilder.getDefaultAnimalInstance();
```

### Work with nested messages

Nested messages are discovered recursively. For the `Animal.Lion` message in the example, the generated wrapper provides a builder similar to:

```matlab
lionBuilder = example.animal.ProtoBuilder.LionBuilder();
lionBuilder.setSpeed(100);
lion = lionBuilder.build();
```

## Generated wrapper methods

For every discovered protobuf message, the generator creates methods equivalent to:

- `<Message>Builder()`
- `parse<Message>From(byte[])`
- `parse<Message>From(String filePath)`
- `parse<Message>DelimitedFrom(String filePath)`
- `getDefault<Message>Instance()`

For enums, it generates helpers for retrieving enum values and numeric values.

## Regenerating after `.proto` changes

Run the platform-specific setup script again whenever you modify the `.proto` files. The generated Java sources and `ProtoBuilder.java` files must be regenerated and recompiled to reflect the changes.

Generated files can be removed with the cleanup utilities in:

```text
Linux/Tools/cleaner.sh
Windows/Tools/cleaner.bat
```

Configure the package or folder names in the cleanup scripts before running them. Review the configured paths carefully because the scripts delete directories.

## Troubleshooting

### `protoc` is not recognized

Install `protoc` and make sure its executable directory is included in `PATH`.

### `javac` cannot find protobuf classes

Check that the protobuf runtime JAR is passed as the first argument and that its version matches `protoc`.

### MATLAB cannot find `ProtoBuilder`

Verify that `javaaddpath` points to the directory containing the compiled package classes. Restart MATLAB if the classes were previously loaded with an older version.

### No package is generated

Confirm that every `.proto` file contains an option such as:

```proto
option java_package = "example.animal";
```

Also confirm that the package directory was generated successfully by `protoc`.

### Setup fails after changing protobuf files

Remove stale generated output, then run the setup script again. Stale `.java` or `.class` files can cause confusing compilation errors.

## Limitations and considerations

- The project currently relies on the Java protobuf code generated by `protoc`.
- The `protoc` compiler and Java runtime JAR should use matching versions.
- Generated output is written relative to the setup directory.
- The setup scripts currently process `.proto` files directly inside the specified input directory.
- MATLAB must be able to load the selected Java runtime and compiled protobuf classes.
- Always review generated output before using it in production workflows.

## Contributing

Contributions are welcome. Useful improvements include:

- Adding automated tests for generated messages and enums.
- Adding a reproducible example project.
- Improving version detection and validation.
- Supporting nested input directories and configurable output paths.
- Adding continuous integration for Linux and Windows.
- Consolidating the shared Java generator implementation.

When submitting a change, include updated documentation and a small reproducible example whenever possible.

## License

No license is currently declared for this repository. Add a license file before distributing the project or accepting external contributions.
