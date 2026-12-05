package de.dhbw.photoalbum.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static de.dhbw.photoalbum.domain.TestPhotos.hash;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PhotoTest {

    private static final long FIFTY_MB = 50L * 1024 * 1024;
    /** Familien-Emoji: ein sichtbares Zeichen, aber 8 UTF-16-Einheiten (A-15). */
    private static final String EMOJI = "👨‍👩‍👧";

    @Test
    @DisplayName("AK-02.2 / AK-02.7: Format, das weder JPEG noch PNG ist, wird abgelehnt")
    void rejectsUnknownFormat() {
        assertThrows(UnsupportedImageFormatException.class,
                () -> new Photo(PhotoId.newId(), hash(1), ImageFormat.UNKNOWN, 1_000));
    }

    @Test
    @DisplayName("AK-02.5: genau 50 MB sind erlaubt")
    void acceptsExactlyMaxSize() {
        Photo photo = new Photo(PhotoId.newId(), hash(1), ImageFormat.PNG, FIFTY_MB);
        assertEquals(Photo.MAX_SIZE_BYTES, photo.sizeBytes());
    }

    @Test
    @DisplayName("AK-02.6: 50 MB + 1 Byte werden abgelehnt")
    void rejectsOneByteOverMaxSize() {
        assertThrows(ImageTooLargeException.class,
                () -> new Photo(PhotoId.newId(), hash(1), ImageFormat.PNG, FIFTY_MB + 1));
    }

    @Test
    @DisplayName("AK-02.8 (A-13): falsches Format und zu groß – nur das Format wird gemeldet")
    void reportsFormatBeforeSize() {
        assertThrows(UnsupportedImageFormatException.class,
                () -> new Photo(PhotoId.newId(), hash(1), ImageFormat.UNKNOWN, 60L * 1024 * 1024));
    }

    @Test
    @DisplayName("AK-05.2: Titel mit genau 100 Zeichen wird gespeichert")
    void acceptsHundredCharacterTitle() {
        Photo photo = new Photo(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000);
        photo.describe("t".repeat(100), "");
        assertEquals(100, photo.title().length());
    }

    @Test
    @DisplayName("AK-05.5: Beschreibung mit genau 500 Zeichen wird gespeichert")
    void acceptsFiveHundredCharacterDescription() {
        Photo photo = new Photo(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000);
        photo.describe("", "d".repeat(500));
        assertEquals(500, photo.description().length());
        assertEquals("", photo.title());
    }

    @Test
    @DisplayName("AK-05.6: Beschreibung mit 501 Zeichen wird abgelehnt, nichts wird geändert")
    void rejectsTooLongDescriptionAtomically() {
        Photo photo = new Photo(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000);

        assertThrows(DescriptionTooLongException.class, () -> photo.describe("Neu", "d".repeat(501)));
        assertEquals("", photo.title());
        assertEquals("", photo.description());
    }

    @Test
    @DisplayName("AK-05.2 (A-15): Titel aus genau 100 Emojis wird gespeichert, ein Emoji zählt als ein Zeichen")
    void acceptsTitleWithMaxEmojis() {
        Photo photo = new Photo(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000);
        String title = EMOJI.repeat(Photo.MAX_TITLE_LENGTH);
        photo.describe(title, "");
        assertEquals(title, photo.title());
    }

    @Test
    @DisplayName("AK-05.3 (A-15): Titel aus 101 Emojis wird abgelehnt, nichts wird geändert")
    void rejectsTitleWithTooManyEmojis() {
        Photo photo = Photo.restore(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000, "Alt", "Alt");

        assertThrows(TitleTooLongException.class,
                () -> photo.describe(EMOJI.repeat(Photo.MAX_TITLE_LENGTH + 1), ""));
        assertEquals("Alt", photo.title());
        assertEquals("Alt", photo.description());
    }

    @Test
    @DisplayName("AK-05.5 (A-15): Beschreibung aus genau 500 Emojis wird gespeichert")
    void acceptsDescriptionWithMaxEmojis() {
        Photo photo = new Photo(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000);
        String description = EMOJI.repeat(Photo.MAX_DESCRIPTION_LENGTH);
        photo.describe("", description);
        assertEquals(description, photo.description());
    }

    @Test
    @DisplayName("AK-05.6 (A-15): Beschreibung aus 501 Emojis wird abgelehnt, nichts wird geändert")
    void rejectsDescriptionWithTooManyEmojis() {
        Photo photo = Photo.restore(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000, "Alt", "Alt");

        assertThrows(DescriptionTooLongException.class,
                () -> photo.describe("", EMOJI.repeat(Photo.MAX_DESCRIPTION_LENGTH + 1)));
        assertEquals("Alt", photo.title());
        assertEquals("Alt", photo.description());
    }

    @Test
    @DisplayName("AK-05.4: Titel und Beschreibung dürfen leer sein")
    void acceptsEmptyTitleAndDescription() {
        Photo photo = Photo.restore(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000, "Alt", "Alt");
        photo.describe("   ", "");
        assertEquals("", photo.title());
        assertEquals("", photo.description());
    }

    @Test
    @DisplayName("AK-05.1 / A-15: Titel und Beschreibung mit 1, 99 bzw. 499 Zeichen sind gültig")
    void acceptsValuesInsideTitleAndDescriptionBoundaries() {
        Photo shortest = new Photo(PhotoId.newId(), hash(2), ImageFormat.JPEG, 1_000);
        shortest.describe("t", "d");

        Photo belowMaximum = new Photo(PhotoId.newId(), hash(3), ImageFormat.JPEG, 1_000);
        belowMaximum.describe("t".repeat(99), "d".repeat(499));

        assertEquals(1, shortest.title().length());
        assertEquals(1, shortest.description().length());
        assertEquals(99, belowMaximum.title().length());
        assertEquals(499, belowMaximum.description().length());
    }
}
