package protobufmatlab.tool;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Turns a folder of {@code .proto} files into loadable classes using only what the package
 * ships: protoc, the relocated protobuf runtime and the Eclipse compiler. Runs inside the
 * JVM of MATLAB, so no JDK is needed.
 */
public final class ProtoBuild {

    private static final String MARKER = ".protobuf-matlab-build";

    private ProtoBuild() {
    }

    /** Command-line entry point: {@code java -jar protobuf-matlab.jar <protoDir> <outputDir>}. */
    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("Usage: java -jar protobuf-matlab.jar <protoDir> <outputDir>");
            System.exit(2);
        }
        Path jar = Paths.get(ProtoBuild.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        System.out.println(build(jar.getParent().getParent().toString(), args[0], args[1]));
    }

    /**
     * Builds the protos and returns the classes directory. Each version of the protos gets its
     * own directory, so unchanged protos are not rebuilt and changed ones never overwrite
     * classes that the JVM has already loaded.
     */
    public static String build(String packageDir, String protoDir, String outputDir) throws Exception {
        Path home = Paths.get(packageDir).toRealPath();
        Path protoRoot = Paths.get(protoDir).toRealPath();
        Path output = Paths.get(outputDir).toAbsolutePath().normalize();
        Path jar = home.resolve("lib").resolve("protobuf-matlab.jar");

        List<Path> protos = find(protoRoot, ".proto").stream()
                .filter(path -> !path.startsWith(home.resolve("include")))
                .collect(Collectors.toList());
        if (protos.isEmpty()) {
            throw new IOException("No .proto files in " + protoRoot);
        }

        Path target = output.resolve(fingerprint(jar, protoRoot, protos));
        if (!Files.exists(target.resolve(MARKER))) {
            Files.createDirectories(output);
            Path work = Files.createTempDirectory(output, "tmp");
            try {
                compile(home, jar, protoRoot, protos, work);
                Files.createFile(work.resolve(MARKER));
                Files.move(work, target, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                deleteTree(work);
            }
        }
        return target.resolve("classes").toString();
    }

    /** Returns the full name of every generated ProtoBuilder class, one per line. */
    public static String builders(String classesDir) throws IOException {
        Path root = Paths.get(classesDir);
        return find(root, "ProtoBuilder.class").stream()
                .filter(path -> path.getFileName().toString().equals("ProtoBuilder.class"))
                .map(path -> root.relativize(path).toString()
                        .replace(File.separatorChar, '.').replaceAll("\\.class$", ""))
                .collect(Collectors.joining("\n"));
    }

    private static void compile(Path home, Path jar, Path protoRoot, List<Path> protos, Path work)
            throws Exception {
        Path generated = Files.createDirectory(work.resolve("generated"));
        Path classes = Files.createDirectory(work.resolve("classes"));

        runProtoc(home, protoRoot, protos, work);
        List<Path> sources = find(generated, ".java");
        for (Path source : sources) {
            String code = new String(Files.readAllBytes(source), StandardCharsets.UTF_8);
            Files.write(source, Relocator.relocateSource(code).getBytes(StandardCharsets.UTF_8));
        }
        runCompiler(home, jar, classes, sources);

        // Called by reflection because the generator is in the unnamed package.
        Class.forName("WrapperGenerator", true, ProtoBuild.class.getClassLoader())
                .getMethod("generate", Path.class, Path.class)
                .invoke(null, classes, generated);
        runCompiler(home, jar, classes, find(generated, "ProtoBuilder.java"));
    }

    private static void runProtoc(Path home, Path protoRoot, List<Path> protos, Path work)
            throws IOException, InterruptedException {
        // An argument file avoids the command-line length limit on Windows.
        List<String> arguments = new ArrayList<>();
        arguments.add("-I" + protoRoot);
        arguments.add("-I" + home.resolve("include"));
        arguments.add("--java_out=" + work.resolve("generated"));
        protos.forEach(path -> arguments.add(path.toString()));
        Path argumentFile = work.resolve("protoc-arguments.txt");
        Files.write(argumentFile, arguments, StandardCharsets.UTF_8);

        // Unzipping drops the executable permission, and the package folder may be read-only.
        Path protoc = home.resolve("protoc").resolve(protocName());
        Path copy = null;
        if (!Files.isExecutable(protoc) && !protoc.toFile().setExecutable(true)) {
            copy = Files.copy(protoc, work.resolve("protoc.exe"));
            copy.toFile().setExecutable(true);
            protoc = copy;
        }
        // Run in the work directory with a relative name, so that only protoc itself has to
        // cope with unusual characters in the path.
        Process process = new ProcessBuilder(protoc.toString(), "@" + argumentFile.getFileName())
                .directory(work.toFile()).redirectErrorStream(true).start();
        process.getOutputStream().close();
        String messages = new String(readAll(process.getInputStream()), StandardCharsets.UTF_8).trim();
        if (process.waitFor() != 0) {
            throw new IOException("protoc reported errors:\n" + messages);
        }
        Files.delete(argumentFile);
        if (copy != null) {
            Files.delete(copy);
        }
    }

    private static String protocName() throws IOException {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
        boolean intel = arch.equals("amd64") || arch.equals("x86_64");
        boolean arm = arch.equals("aarch64") || arch.equals("arm64");
        if (os.startsWith("windows") && (intel || arm)) {
            return "windows-x86_64.exe"; // Windows on ARM emulates x86_64
        } else if (os.startsWith("linux") && intel) {
            return "linux-x86_64.exe";
        } else if (os.startsWith("mac") && (intel || arm)) {
            return arm ? "osx-aarch_64.exe" : "osx-x86_64.exe";
        }
        throw new IOException("No bundled protoc for " + os + " on " + arch);
    }

    private static void runCompiler(Path home, Path jar, Path classes, List<Path> sources) throws Exception {
        List<String> arguments = new ArrayList<>(Arrays.asList(
                "-source", "1.8", "-target", "1.8", "-encoding", "UTF-8", "-nowarn", "-proc:none",
                "-classpath", jar + File.pathSeparator + classes, "-d", classes.toString()));
        sources.forEach(path -> arguments.add(path.toString()));

        // Loaded separately so that it cannot clash with Eclipse classes used by MATLAB.
        URL[] compilerPath = {home.resolve("lib").resolve("ecj.jar").toUri().toURL()};
        StringWriter messages = new StringWriter();
        boolean success;
        try (URLClassLoader loader =
                new URLClassLoader(compilerPath, ClassLoader.getSystemClassLoader().getParent())) {
            Class<?> compiler = loader.loadClass("org.eclipse.jdt.internal.compiler.batch.Main");
            PrintWriter writer = new PrintWriter(messages);
            Object instance = compiler.getConstructor(PrintWriter.class, PrintWriter.class, boolean.class)
                    .newInstance(writer, writer, false);
            success = (Boolean) compiler.getMethod("compile", String[].class)
                    .invoke(instance, (Object) arguments.toArray(new String[0]));
            writer.flush();
        }
        if (!success) {
            throw new IOException("Could not compile the generated classes:\n" + messages);
        }
    }

    /** Identifies the protos and the version of this package. */
    private static String fingerprint(Path jar, Path protoRoot, List<Path> protos) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(digestOf(Files.readAllBytes(jar)));
        for (Path proto : protos) {
            String name = protoRoot.relativize(proto).toString().replace(File.separatorChar, '/');
            digest.update(digestOf(name.getBytes(StandardCharsets.UTF_8)));
            digest.update(digestOf(Files.readAllBytes(proto)));
        }
        StringBuilder text = new StringBuilder();
        for (byte value : Arrays.copyOf(digest.digest(), 8)) {
            text.append(String.format("%02x", value));
        }
        return text.toString();
    }

    private static byte[] digestOf(byte[] data) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }

    private static List<Path> find(Path root, String suffix) throws IOException {
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(path -> path.toString().endsWith(suffix) && Files.isRegularFile(path))
                    .sorted().collect(Collectors.toList());
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int count; (count = in.read(buffer)) > 0; ) {
            out.write(buffer, 0, count);
        }
        return out.toByteArray();
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        List<Path> files;
        try (Stream<Path> paths = Files.walk(root)) {
            files = paths.collect(Collectors.toList());
        }
        Collections.reverse(files);
        for (Path file : files) {
            Files.deleteIfExists(file);
        }
    }
}
