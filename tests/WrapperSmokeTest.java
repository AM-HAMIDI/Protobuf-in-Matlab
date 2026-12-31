import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Exercises the generated wrappers the same way MATLAB code would call them. */
public final class WrapperSmokeTest {

    public static void main(String[] args) throws Exception {
        test.zoo.Zoo.Cat cat = test.zoo.ProtoBuilder.CatBuilder()
                .setToy(test.zoo.ProtoBuilder.Cat_ToyBuilder().setLabel("ball"))
                .build();
        check(cat.equals(test.zoo.ProtoBuilder.parseCatFrom(cat.toByteArray())), "byte round trip");

        Path file = Files.createTempFile("cat", ".bin");
        try {
            try (OutputStream out = new FileOutputStream(file.toFile())) {
                cat.writeTo(out);
            }
            check(cat.equals(test.zoo.ProtoBuilder.parseCatFrom(file.toString())), "file round trip");
            try (OutputStream out = new FileOutputStream(file.toFile())) {
                cat.writeDelimitedTo(out);
            }
            check(cat.equals(test.zoo.ProtoBuilder.parseCatDelimitedFrom(file.toString())),
                    "delimited round trip");
        } finally {
            Files.delete(file);
        }

        check(test.zoo.ProtoBuilder.Dog_ToyBuilder().setWeight(3).build().getWeight() == 3,
                "same-named nested messages");
        check(test.zoo.ProtoBuilder.getColorNumber(test.zoo.ProtoBuilder.getColor_WHITE()) == 1,
                "top-level enum");
        check(test.zoo.ProtoBuilder.getSizeFromNumber(1) == test.zoo.ProtoBuilder.getSize_LARGE(),
                "nested enum");
        check(test.zoo.ProtoBuilder.getDefaultDogInstance().getScoresCount() == 0, "default instance");
        check(test.shapes.ProtoBuilder.CircleBuilder().setRadius(2).build().getRadius() == 2,
                "java_multiple_files");

        System.out.println("All tests passed.");
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("Failed: " + name);
        }
    }
}
