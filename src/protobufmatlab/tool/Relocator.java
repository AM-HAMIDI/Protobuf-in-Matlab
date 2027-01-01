package protobufmatlab.tool;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Renames the Java package {@code com.google.protobuf} to {@code protobufmatlab}.
 *
 * <p>MATLAB has its own, older protobuf on the static class path, which always wins over
 * {@code javaaddpath}. A private package name lets both versions live side by side.
 */
public final class Relocator {

    private static final String OLD_PACKAGE = "com.google.protobuf";
    private static final String NEW_PACKAGE = "protobufmatlab";

    /** A string literal (left alone, it may hold a serialized descriptor) or the old package name. */
    private static final Pattern SOURCE_TOKEN =
            Pattern.compile("\"(?:[^\"\\\\]|\\\\.)*+\"|\\bcom\\.google\\.protobuf\\b");

    /** A string constant that is exactly a class name, as used for reflection. */
    private static final Pattern CLASS_NAME = Pattern.compile("com\\.google\\.protobuf\\.[\\w.$]+");

    private Relocator() {
    }

    /** Rewrites every class file below the given directory in place. */
    public static void main(String[] args) throws IOException {
        List<Path> files;
        try (Stream<Path> paths = Files.walk(Paths.get(args[0]))) {
            files = paths.filter(path -> path.toString().endsWith(".class")).collect(Collectors.toList());
        }
        for (Path file : files) {
            Files.write(file, relocateClass(Files.readAllBytes(file)));
        }
    }

    static String relocateSource(String source) {
        Matcher matcher = SOURCE_TOKEN.matcher(source);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String token = matcher.group();
            matcher.appendReplacement(result,
                    Matcher.quoteReplacement(token.equals(OLD_PACKAGE) ? NEW_PACKAGE : token));
        }
        return matcher.appendTail(result).toString();
    }

    /** All names in a class file live in its constant pool, so only that part is rewritten. */
    private static byte[] relocateClass(byte[] classFile) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(classFile));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);

        copy(in, out, 8); // magic and version
        int count = in.readUnsignedShort();
        out.writeShort(count);
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            out.writeByte(tag);
            switch (tag) {
                case 1: // Utf8
                    out.writeUTF(relocateName(in.readUTF()));
                    break;
                case 5: // Long
                case 6: // Double
                    copy(in, out, 8);
                    i++; // takes two slots
                    break;
                case 7: // Class
                case 8: // String
                case 16: // MethodType
                case 19: // Module
                case 20: // Package
                    copy(in, out, 2);
                    break;
                case 15: // MethodHandle
                    copy(in, out, 3);
                    break;
                case 3: // Integer
                case 4: // Float
                case 9: // Fieldref
                case 10: // Methodref
                case 11: // InterfaceMethodref
                case 12: // NameAndType
                case 17: // Dynamic
                case 18: // InvokeDynamic
                    copy(in, out, 4);
                    break;
                default:
                    throw new IOException("Unknown constant pool tag " + tag);
            }
        }
        copy(in, out, in.available());
        return bytes.toByteArray();
    }

    private static String relocateName(String name) {
        if (CLASS_NAME.matcher(name).matches()) {
            return NEW_PACKAGE + name.substring(OLD_PACKAGE.length());
        }
        return name.replace("com/google/protobuf/", NEW_PACKAGE + "/");
    }

    private static void copy(DataInputStream in, DataOutputStream out, int length) throws IOException {
        byte[] buffer = new byte[length];
        in.readFully(buffer);
        out.write(buffer);
    }
}
