import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Uses the unzipped package the way protobuf_load.m does: through a class loader below the
 * system one. Run it with another protobuf version on the class path to reproduce the
 * conflict with the protobuf that MATLAB ships.
 */
public final class PackageTest {

    public static void main(String[] args) throws Exception {
        File home = new File(args[0]).getAbsoluteFile();
        Path work = Files.createTempDirectory("protobuf matlab test");
        Path protos = Files.createDirectory(work.resolve("my protos"));
        Path output = work.resolve("output");
        URL jar = new File(home, "lib/protobuf-matlab.jar").toURI().toURL();

        write(protos, "syntax = \"proto3\"; package t; import \"google/protobuf/timestamp.proto\";"
                + " message A { string com = 1; google.protobuf.Timestamp at = 2; map<string, int32> m = 3; }");
        String first = build(jar, home, protos, output);
        check(first.equals(build(jar, home, protos, output)), "unchanged protos are not rebuilt");

        try (URLClassLoader loader = new URLClassLoader(
                new URL[] {jar, new File(first).toURI().toURL()}, ClassLoader.getSystemClassLoader())) {
            Class<?> api = loader.loadClass("t.ProtoBuilder");
            Object builder = api.getMethod("ABuilder").invoke(null);
            builder.getClass().getMethod("setCom", String.class).invoke(builder, "com.google.protobuf");
            Object message = builder.getClass().getMethod("build").invoke(builder);
            byte[] bytes = (byte[]) message.getClass().getMethod("toByteArray").invoke(message);
            Object copy = api.getMethod("parseAFrom", byte[].class).invoke(null, (Object) bytes);
            check(message.equals(copy), "round trip");
            check(copy.toString().contains("com.google.protobuf"), "text format");
            check(message.getClass().getSuperclass().getName().startsWith("protobufmatlab."), "private runtime");
        }

        write(protos, "syntax = \"proto3\"; package t; message A { int32 changed = 1; }");
        check(!first.equals(build(jar, home, protos, output)), "changed protos are rebuilt");

        write(protos, "syntax = \"proto3\"; message A { Missing x = 1; }");
        try {
            build(jar, home, protos, output);
            check(false, "invalid protos are rejected");
        } catch (InvocationTargetException e) {
            check(e.getCause().getMessage().contains("\"Missing\" is not defined"), "protoc error is reported");
        }
        check(output.toFile().list().length == 2, "no leftovers: " + Arrays.toString(output.toFile().list()));
        System.out.println("Package test passed on Java " + System.getProperty("java.version"));
    }

    private static String build(URL jar, File home, Path protos, Path output) throws Exception {
        try (URLClassLoader loader = new URLClassLoader(new URL[] {jar}, ClassLoader.getSystemClassLoader())) {
            return (String) loader.loadClass("protobufmatlab.tool.ProtoBuild")
                    .getMethod("build", String.class, String.class, String.class)
                    .invoke(null, home.toString(), protos.toString(), output.toString());
        }
    }

    private static void write(Path folder, String proto) throws Exception {
        Files.write(folder.resolve("a.proto"), proto.getBytes(StandardCharsets.UTF_8));
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("Failed: " + name);
        }
    }
}
