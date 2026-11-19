package de.dhbw.photoalbum.domain;

/** Hilfsmethoden für Testdaten: gültige Fotos mit eindeutigem oder gewünschtem Inhalts-Hash. */
public final class TestPhotos {

    private TestPhotos() {
    }

    /** Hash aus einer Zahl, z. B. hash(7) = "000...007". Gleiche Zahl = gleicher Inhalt. */
    public static ContentHash hash(int n) {
        return new ContentHash(String.format("%064x", n));
    }

    public static Photo jpeg(int contentNumber) {
        return new Photo(PhotoId.newId(), hash(contentNumber), ImageFormat.JPEG, 3_000_000);
    }

    public static Album albumWith(int photoCount) {
        Album album = new Album(AlbumId.newId(), new AlbumName("Urlaub"));
        for (int i = 1; i <= photoCount; i++) {
            album.addPhoto(jpeg(i));
        }
        return album;
    }
}
