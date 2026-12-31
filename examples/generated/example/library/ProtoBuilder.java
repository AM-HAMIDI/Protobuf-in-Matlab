package example.library;

public final class ProtoBuilder {

    public static example.library.Book.Builder BookBuilder() {
        return example.library.Book.newBuilder();
    }

    public static example.library.Book getDefaultBookInstance() {
        return example.library.Book.getDefaultInstance();
    }

    public static example.library.Book parseBookFrom(byte[] data) throws java.lang.Exception {
        return example.library.Book.parseFrom(data);
    }

    public static example.library.Book parseBookFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.library.Book.parseFrom(in);
        }
    }

    public static example.library.Book parseBookDelimitedFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.library.Book.parseDelimitedFrom(in);
        }
    }

    public static example.library.Book.Author.Builder AuthorBuilder() {
        return example.library.Book.Author.newBuilder();
    }

    public static example.library.Book.Author getDefaultAuthorInstance() {
        return example.library.Book.Author.getDefaultInstance();
    }

    public static example.library.Book.Author parseAuthorFrom(byte[] data) throws java.lang.Exception {
        return example.library.Book.Author.parseFrom(data);
    }

    public static example.library.Book.Author parseAuthorFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.library.Book.Author.parseFrom(in);
        }
    }

    public static example.library.Book.Author parseAuthorDelimitedFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.library.Book.Author.parseDelimitedFrom(in);
        }
    }

    public static int getGenreNumber(example.library.Genre value) {
        return value.getNumber();
    }

    public static example.library.Genre getGenreFromNumber(int number) {
        return example.library.Genre.forNumber(number);
    }

    public static example.library.Genre getGenre_GENRE_UNKNOWN() {
        return example.library.Genre.GENRE_UNKNOWN;
    }

    public static example.library.Genre getGenre_FICTION() {
        return example.library.Genre.FICTION;
    }

    public static example.library.Genre getGenre_SCIENCE() {
        return example.library.Genre.SCIENCE;
    }

    public static example.library.Library.Builder LibraryBuilder() {
        return example.library.Library.newBuilder();
    }

    public static example.library.Library getDefaultLibraryInstance() {
        return example.library.Library.getDefaultInstance();
    }

    public static example.library.Library parseLibraryFrom(byte[] data) throws java.lang.Exception {
        return example.library.Library.parseFrom(data);
    }

    public static example.library.Library parseLibraryFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.library.Library.parseFrom(in);
        }
    }

    public static example.library.Library parseLibraryDelimitedFrom(java.lang.String filePath) throws java.lang.Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(filePath)) {
            return example.library.Library.parseDelimitedFrom(in);
        }
    }
}
