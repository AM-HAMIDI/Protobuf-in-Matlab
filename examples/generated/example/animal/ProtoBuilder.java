package example.animal;

public final class ProtoBuilder {

    public static example.animal.AnimalOuterClass.Animal.Builder AnimalBuilder() {
        return example.animal.AnimalOuterClass.Animal.newBuilder();
    }

    public static example.animal.AnimalOuterClass.Animal getDefaultAnimalInstance() {
        return example.animal.AnimalOuterClass.Animal.getDefaultInstance();
    }

    public static example.animal.AnimalOuterClass.Animal parseAnimalFrom(byte[] data) throws java.lang.Exception {
        return example.animal.AnimalOuterClass.Animal.parseFrom(data);
    }

    public static example.animal.AnimalOuterClass.Animal parseAnimalFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.animal.AnimalOuterClass.Animal.parseFrom(in);
        }
    }

    public static example.animal.AnimalOuterClass.Animal parseAnimalDelimitedFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.animal.AnimalOuterClass.Animal.parseDelimitedFrom(in);
        }
    }

    public static int getDietNumber(example.animal.AnimalOuterClass.Animal.Diet value) {
        return value.getNumber();
    }

    public static example.animal.AnimalOuterClass.Animal.Diet getDietFromNumber(int number) {
        return example.animal.AnimalOuterClass.Animal.Diet.forNumber(number);
    }

    public static example.animal.AnimalOuterClass.Animal.Diet getDiet_HERBIVORE() {
        return example.animal.AnimalOuterClass.Animal.Diet.HERBIVORE;
    }

    public static example.animal.AnimalOuterClass.Animal.Diet getDiet_CARNIVORE() {
        return example.animal.AnimalOuterClass.Animal.Diet.CARNIVORE;
    }

    public static example.animal.AnimalOuterClass.Animal.Lion.Builder LionBuilder() {
        return example.animal.AnimalOuterClass.Animal.Lion.newBuilder();
    }

    public static example.animal.AnimalOuterClass.Animal.Lion getDefaultLionInstance() {
        return example.animal.AnimalOuterClass.Animal.Lion.getDefaultInstance();
    }

    public static example.animal.AnimalOuterClass.Animal.Lion parseLionFrom(byte[] data) throws java.lang.Exception {
        return example.animal.AnimalOuterClass.Animal.Lion.parseFrom(data);
    }

    public static example.animal.AnimalOuterClass.Animal.Lion parseLionFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.animal.AnimalOuterClass.Animal.Lion.parseFrom(in);
        }
    }

    public static example.animal.AnimalOuterClass.Animal.Lion parseLionDelimitedFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.animal.AnimalOuterClass.Animal.Lion.parseDelimitedFrom(in);
        }
    }
}
