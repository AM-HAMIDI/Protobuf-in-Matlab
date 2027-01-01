import com.google.protobuf.Message;
import com.google.protobuf.ProtocolMessageEnum;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Generates a MATLAB-friendly {@code ProtoBuilder.java} facade for every Java package
 * of compiled protobuf classes.
 *
 * <p>MATLAB cannot conveniently reach nested Java classes, so each message and enum
 * gets a set of static methods on a single top-level class.
 *
 * <p>Usage: {@code java WrapperGenerator <classesDir> <sourceOutputDir>}
 */
public final class WrapperGenerator {

    private static final String WRAPPER_NAME = "ProtoBuilder";

    private WrapperGenerator() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("Usage: java WrapperGenerator <classesDir> <sourceOutputDir>");
            System.exit(2);
        }
        for (Path file : generate(Paths.get(args[0]).toAbsolutePath(), Paths.get(args[1]).toAbsolutePath())) {
            System.out.println("Generated " + file);
        }
    }

    /** Writes one wrapper per Java package and returns the files. */
    public static List<Path> generate(Path classesDir, Path sourceDir) throws Exception {
        Map<String, List<Class<?>>> packages = findProtobufTypes(classesDir);
        if (packages.isEmpty()) {
            throw new IllegalStateException("No protobuf messages or enums found in " + classesDir);
        }
        List<Path> files = new ArrayList<>();
        for (Map.Entry<String, List<Class<?>>> entry : packages.entrySet()) {
            files.add(writeWrapper(sourceDir, entry.getKey(), entry.getValue()));
        }
        return files;
    }

    /** Returns the generated message and enum classes, grouped by Java package. */
    private static Map<String, List<Class<?>>> findProtobufTypes(Path classesDir)
            throws IOException, ClassNotFoundException {
        List<String> classNames;
        try (Stream<Path> paths = Files.walk(classesDir)) {
            classNames = paths
                    .filter(path -> path.toString().endsWith(".class"))
                    .map(path -> classesDir.relativize(path).toString()
                            .replace(File.separatorChar, '.')
                            .replaceAll("\\.class$", ""))
                    .sorted()
                    .collect(Collectors.toList());
        }

        Map<String, List<Class<?>>> packages = new TreeMap<>();
        URL[] classPath = {classesDir.toUri().toURL()};
        try (URLClassLoader loader = new URLClassLoader(classPath, WrapperGenerator.class.getClassLoader())) {
            for (String className : classNames) {
                Class<?> type = Class.forName(className, false, loader);
                if (isMessage(type) || isEnum(type)) {
                    Package pkg = type.getPackage();
                    String packageName = pkg == null ? "" : pkg.getName();
                    packages.computeIfAbsent(packageName, key -> new ArrayList<>()).add(type);
                }
            }
        }
        return packages;
    }

    private static boolean isMessage(Class<?> type) {
        // Excludes builders, which implement Message.Builder, and the *OrBuilder interfaces.
        return !type.isInterface() && Message.class.isAssignableFrom(type);
    }

    private static boolean isEnum(Class<?> type) {
        return type.isEnum() && ProtocolMessageEnum.class.isAssignableFrom(type);
    }

    private static Path writeWrapper(Path sourceDir, String packageName, List<Class<?>> types)
            throws IOException {
        Map<String, Long> nameCounts = types.stream()
                .collect(Collectors.groupingBy(Class::getSimpleName, Collectors.counting()));

        Path directory = sourceDir.resolve(packageName.replace('.', File.separatorChar));
        Files.createDirectories(directory);
        Path file = directory.resolve(WRAPPER_NAME + ".java");

        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            if (!packageName.isEmpty()) {
                out.write("package " + packageName + ";\n\n");
            }
            out.write("public final class " + WRAPPER_NAME + " {\n");
            for (Class<?> type : types) {
                String name = methodName(type, nameCounts.get(type.getSimpleName()) > 1);
                if (isEnum(type)) {
                    writeEnumMethods(out, type, name);
                } else {
                    writeMessageMethods(out, type.getCanonicalName(), name);
                }
            }
            out.write("}\n");
        }
        return file;
    }

    /**
     * The simple class name, or, when two types in a package share it (for example
     * {@code Cat.Toy} and {@code Dog.Toy}), the underscore-joined nesting path.
     */
    private static String methodName(Class<?> type, boolean ambiguous) {
        if (!ambiguous) {
            return type.getSimpleName();
        }
        StringBuilder name = new StringBuilder(type.getSimpleName());
        // Stop at the first non-message: that is protoc's file-level holder class, not a proto scope.
        for (Class<?> outer = type.getEnclosingClass(); outer != null && isMessage(outer);
                outer = outer.getEnclosingClass()) {
            name.insert(0, outer.getSimpleName() + "_");
        }
        return name.toString();
    }

    private static void writeMessageMethods(BufferedWriter out, String type, String name)
            throws IOException {
        writeMethod(out, type + ".Builder " + name + "Builder()",
                "return " + type + ".newBuilder();");
        writeMethod(out, type + " getDefault" + name + "Instance()",
                "return " + type + ".getDefaultInstance();");
        writeMethod(out, type + " parse" + name + "From(byte[] data) throws java.lang.Exception",
                "return " + type + ".parseFrom(data);");
        writeFileParser(out, type, "parse" + name + "From", "parseFrom");
        writeFileParser(out, type, "parse" + name + "DelimitedFrom", "parseDelimitedFrom");
    }

    private static void writeFileParser(BufferedWriter out, String type, String method, String delegate)
            throws IOException {
        writeMethod(out, type + " " + method + "(java.lang.String filePath) throws java.lang.Exception",
                "try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {",
                "    return " + type + "." + delegate + "(in);",
                "}");
    }

    private static void writeEnumMethods(BufferedWriter out, Class<?> enumType, String name)
            throws IOException {
        String type = enumType.getCanonicalName();
        writeMethod(out, "int get" + name + "Number(" + type + " value)",
                "return value.getNumber();");
        writeMethod(out, type + " get" + name + "FromNumber(int number)",
                "return " + type + ".forNumber(number);");
        for (Object constant : enumType.getEnumConstants()) {
            String value = ((Enum<?>) constant).name();
            // UNRECOGNIZED is added by protoc and is not a value declared in the .proto file.
            if (!value.equals("UNRECOGNIZED")) {
                writeMethod(out, type + " get" + name + "_" + value + "()",
                        "return " + type + "." + value + ";");
            }
        }
    }

    private static void writeMethod(BufferedWriter out, String signature, String... body)
            throws IOException {
        out.write("\n    public static " + signature + " {\n");
        for (String line : body) {
            out.write("        " + line + "\n");
        }
        out.write("    }\n");
    }
}
