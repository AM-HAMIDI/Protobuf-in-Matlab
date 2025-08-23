import com.google.protobuf.Descriptors.*;
import com.google.protobuf.*;
import java.lang.reflect.Method;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

public class WrapperGenerator {
    static Path currentPackage;
    static Path srcPackage;
    static Path wrapperFilePath;

    public static void main(String[] args) {
        try {
            generateWrapperClass(args[0]);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void generateWrapperClass(String packagePath) throws IOException {
        // CurrentPackage is path for current folder:
        currentPackage = Paths.get("").toAbsolutePath();

        // srcPackage is path for .class folder
        srcPackage = Paths.get(packagePath).toAbsolutePath();

        // WrapperFilePath is path for path of ProtoWrapper in .class folders
        wrapperFilePath = srcPackage.resolve("ProtoBuilder.java");

        try (BufferedWriter writer = Files.newBufferedWriter(wrapperFilePath, StandardCharsets.UTF_8)) {
            String packageRelativePath = currentPackage.relativize(srcPackage.toAbsolutePath()).toString();
            String fullPackageName = pathAdapter(packageRelativePath);
            importPackages(writer , fullPackageName);

            writer.write("public class ProtoBuilder {\n\n");
            //loop through .class files inside targetPackage recursively
            try (Stream<Path> paths = Files.walk(srcPackage)) {
                paths.filter(Files::isRegularFile)
                     // Check only .class files
                     .filter(path -> path.toString().endsWith(".class"))
                     // Skip inner or synthetic classes
                     .filter(path -> !path.getFileName().toString().contains("$"))
                     // Loop through each filtered class file
                     .forEach(classFile -> {
                         try {
                             startParser(classFile, writer);
                         } catch (Exception e) {
                             e.printStackTrace();
                         }
                     });
            }            
            writer.write("}\n");

            writer.close();
        }
    }

    public static String pathAdapter(String path){
        return path
                .replace('/', '.') // for linux OS
                .replace('\\', '.'); // for Windows OS
    }

    public static void importPackages(BufferedWriter writer , String fullPackageName) throws IOException{
        writer.write("package " + fullPackageName + ";\n\n");
        writer.write("import java.io.FileInputStream;\n");
        writer.write("import java.io.IOException;\n");
        writer.write("import com.google.protobuf.*;\n\n");
    }

    private static void startParser(Path classFilePath, BufferedWriter writer) throws Exception {
    
        String classRelativePath = currentPackage.relativize(classFilePath.toAbsolutePath()).toString();
        String fullClassName = classRelativePath
            .replace('/', '.') // for linux OS
            .replace('\\', '.') // for Windows OS
            .replaceAll("\\.class$", "");

        try {
            Class<?> clazz = Class.forName(fullClassName);

            Method getDescriptorMethod = clazz.getMethod("getDescriptor");
            FileDescriptor fileDescriptor = (FileDescriptor) getDescriptorMethod.invoke(null);

            for (Descriptor descriptor : fileDescriptor.getMessageTypes()) {
                recursiveParser(clazz.getName(), descriptor, 0, writer);
            }

        } catch (NoSuchMethodException e) {
            System.out.println("Skipping " + fullClassName + " (no getDescriptor)");
        } catch (Throwable t) {
            System.err.println("Error processing class: " + fullClassName);
            t.printStackTrace();
        }
    }

    private static void recursiveParser(String baseClass, Descriptor descriptor, int indent, BufferedWriter writer) throws IOException {
        // Handle Message :
        String messageName = descriptor.getName();
        String newBaseClass = baseClass + "." + messageName;

        writeMessageMethods(newBaseClass, messageName, writer);

        //Handle Enums : 
        for (EnumDescriptor enumDesc : descriptor.getEnumTypes()) {
            writeEnumMethods(newBaseClass + "." + enumDesc.getName(), enumDesc, writer);
        }

        //Handle Nestend Messages : 
        for (Descriptor message : descriptor.getNestedTypes()) {
            if (!message.getOptions().getMapEntry()) {
                recursiveParser(newBaseClass, message, indent + 1, writer);
            }
        }
    }

    private static boolean writeEnumMethods(String newBaseClass , EnumDescriptor enumDesc , BufferedWriter writer){
        String enumName = enumDesc.getName();
        boolean enumMethodsWrited = writeGetEnumNumberMethod(newBaseClass , enumName, writer) &&
            writeGetEnumFromNumberMethod(newBaseClass , enumName , writer);

        for(EnumValueDescriptor enumVal : enumDesc.getValues()){
            enumMethodsWrited = enumMethodsWrited && writeEnumValueMethod(newBaseClass , enumName , enumVal.getName() , writer);
        }

        return enumMethodsWrited;
    }

    private static boolean writeGetEnumNumberMethod(String newBaseClass , String enumName , BufferedWriter writer){
        try {
            writer.write("    public static int get" + enumName + "Number(" + newBaseClass + " " + enumName + ") {\n");
            writer.write("        return " + enumName + ".getNumber();\n");
            writer.write("    }\n\n");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean writeGetEnumFromNumberMethod(String newBaseClass , String enumName , BufferedWriter writer){
        try {
            writer.write("    public static " + newBaseClass + " get" + enumName + "FromNumber(int number){\n");
            writer.write("        return " + newBaseClass + ".forNumber(number);\n");
            writer.write("    }\n\n");
            return true;
        } catch (IOException e) {
            return false;
        }
    } 

    private static boolean writeEnumValueMethod(String newBaseClass , String enumName , String enumValueName , BufferedWriter writer){
        try {
            writer.write("    public static " + newBaseClass + " get" + enumName + "_" + enumValueName + "(){\n");
            writer.write("        return " + newBaseClass + "." +  enumValueName +  ";\n");
            writer.write("    }\n\n");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean writeMessageMethods(String newBaseClass, String messageName, BufferedWriter writer) throws IOException {
        return writeBuildMethod(newBaseClass, messageName, writer)
            && writeParserMethods(newBaseClass, messageName, writer)
            && writeGetDefaultMethod(newBaseClass, messageName, writer);
    }

    private static boolean writeBuildMethod(String newBaseClass, String messageName, BufferedWriter writer) {
        try {
            writer.write("    public static " + newBaseClass + ".Builder " + messageName + "Builder() {\n");
            writer.write("        return " + newBaseClass + ".newBuilder();\n");
            writer.write("    }\n\n");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean writeParserMethods(String newBaseClass, String messageName, BufferedWriter writer) {
        return writeByteParserMethod(newBaseClass , messageName , writer)
            && writeFileParserMethod(newBaseClass , messageName , writer)
            && writeFileDelimitedParserMethod(newBaseClass , messageName , writer);
    }

    private static boolean writeByteParserMethod(String newBaseClass , String messageName , BufferedWriter writer){
        try {
            writer.write("    public static " + newBaseClass + " parse" + messageName + "From(byte[] data) throws Exception {\n");
            writer.write("        return " + newBaseClass + ".parseFrom(data);\n");
            writer.write("    }\n\n");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean writeFileParserMethod(String newBaseClass , String messageName , BufferedWriter writer){
        try {
            writer.write("    public static " + newBaseClass + " parse" + messageName + "From(String filePath) throws Exception {\n");
            writer.write("        FileInputStream fis = new FileInputStream(filePath);\n");
            writer.write("        return " + newBaseClass + ".parseFrom(fis);\n");
            writer.write("    }\n\n");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean writeFileDelimitedParserMethod(String newBaseClass , String messageName , BufferedWriter writer){
        try {
            writer.write("    public static " + newBaseClass + " parse" + messageName + "DelimitedFrom(String filePath) throws Exception {\n");
            writer.write("        FileInputStream fis = new FileInputStream(filePath);\n");
            writer.write("        return " + newBaseClass + ".parseDelimitedFrom(fis);\n");
            writer.write("    }\n\n");
            return true;
        } catch (IOException e) {
            return false;
        }
    }


    private static boolean writeGetDefaultMethod(String newBaseClass, String messageName, BufferedWriter writer) {
        try {
            writer.write("    public static " + newBaseClass + " getDefault" + messageName + "Instance() {\n");
            writer.write("        return " + newBaseClass + ".getDefaultInstance();\n");
            writer.write("    }\n\n");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

}



