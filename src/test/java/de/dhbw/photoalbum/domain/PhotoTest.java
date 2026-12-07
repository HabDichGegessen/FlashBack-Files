package de.dhbw.photoalbum.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static de.dhbw.photoalbum.domain.TestPhotos.hash;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    @Tag("grenze")
    @DisplayName("AK-02.5: genau 50 MB sind erlaubt")
    void acceptsExactlyMaxSize() {
        Photo photo = new Photo(PhotoId.newId(), hash(1), ImageFormat.PNG, FIFTY_MB);
        assertEquals(Photo.MAX_SIZE_BYTES, photo.sizeBytes());
    }

    @Test
    @Tag("fehler")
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
    @Tag("grenze")
    @DisplayName("AK-05.2: Titel mit genau 100 Zeichen wird gespeichert")
    void acceptsHundredCharacterTitle() {
        Photo photo = new Photo(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000);
        photo.describe("t".repeat(100), "");
        assertEquals(100, photo.title().length());
    }

    @Test
    @Tag("grenze")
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
    @Tag("grenze")
    @DisplayName("AK-05.1: Titel mit 1 und 99 Zeichen sind gültig")
    void acceptsTitleInsideLengthBoundaries() {
        Photo photo = new Photo(PhotoId.newId(), hash(2), ImageFormat.JPEG, 1_000);
        photo.describe("t", "");

        assertEquals(1, photo.title().length());

        photo.describe("t".repeat(99), "");

        assertEquals(99, photo.title().length());
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-05.1: Beschreibung mit 1 und 499 Zeichen ist gültig")
    void acceptsDescriptionInsideLengthBoundaries() {
        Photo photo = new Photo(PhotoId.newId(), hash(3), ImageFormat.JPEG, 1_000);
        photo.describe("", "d");

        assertEquals(1, photo.description().length());

        photo.describe("", "d".repeat(499));

        assertEquals(499, photo.description().length());
    }

    @Test
    @Tag("fehler")
    @DisplayName("Whitebox (Photo-Konstruktor): negative Dateigröße wird abgelehnt")
    void rejectsNegativeSize() {
        assertThrows(IllegalArgumentException.class,
                () -> new Photo(PhotoId.newId(), hash(1), ImageFormat.JPEG, -1));
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-05.4 (Whitebox describe): null als Titel und Beschreibung gilt als leer")
    void treatsNullTitleAndDescriptionAsEmpty() {
        Photo photo = Photo.restore(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000, "Alt", "Alt");

        photo.describe(null, null);

        assertEquals("", photo.title());
        assertEquals("", photo.description());
    }

    // ---- Tags (CR-1.3, FA-13, FA-14) ----

    private static Photo photoWithTags(String... tags) {
        return Photo.restore(PhotoId.newId(), hash(4), ImageFormat.JPEG, 1_000, "", "", List.of(tags));
    }

    private static List<String> tagsOf(Photo photo) {
        return photo.tags().stream().map(PhotoTag::value).toList();
    }

    @Test
    @DisplayName("AK-13.1: Foto ohne Tags bekommt den Tag „Strand“")
    void assignsTag() {
        Photo photo = photoWithTags();

        photo.assignTag(new PhotoTag("Strand"));

        assertEquals(List.of("Strand"), tagsOf(photo));
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-13.2: Foto mit 4 Tags bekommt einen fünften")
    void acceptsFifthTag() {
        Photo photo = photoWithTags("a", "b", "c", "d");

        photo.assignTag(new PhotoTag("e"));

        assertEquals(Photo.MAX_TAGS, photo.tags().size());
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.3: sechster Tag wird abgelehnt, das Foto behält seine 5 Tags")
    void rejectsSixthTag() {
        Photo photo = photoWithTags("a", "b", "c", "d", "e");

        assertThrows(TooManyTagsException.class, () -> photo.assignTag(new PhotoTag("f")));
        assertEquals(List.of("a", "b", "c", "d", "e"), tagsOf(photo));
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.8: „strand“ wird abgelehnt, wenn das Foto „Strand“ schon hat")
    void rejectsTagThatDiffersOnlyInCase() {
        Photo photo = photoWithTags("Strand");

        assertThrows(DuplicateTagException.class, () -> photo.assignTag(new PhotoTag("strand")));
        assertEquals(List.of("Strand"), tagsOf(photo));
    }

    @Test
    @DisplayName("AK-13.15 (A-22): 5 Tags und ein vorhandener Tag; gemeldet wird das Duplikat")
    void reportsDuplicateTagBeforeTooManyTags() {
        Photo photo = photoWithTags("a", "b", "c", "d", "e");

        assertThrows(DuplicateTagException.class, () -> photo.assignTag(new PhotoTag("A")));
    }

    @Test
    @DisplayName("AK-13.9: derselbe Tag an Foto B lässt Foto A unverändert")
    void sameTagOnOtherPhoto() {
        Photo a = photoWithTags("Strand");
        Photo b = photoWithTags();

        b.assignTag(new PhotoTag("Strand"));

        assertEquals(List.of("Strand"), tagsOf(b));
        assertEquals(List.of("Strand"), tagsOf(a));
    }

    @Test
    @DisplayName("AK-14.1: „Strand“ wird entfernt, „Sommer“ bleibt")
    void removesTag() {
        Photo photo = photoWithTags("Strand", "Sommer");

        photo.removeTag(new PhotoTag("Strand"));

        assertEquals(List.of("Sommer"), tagsOf(photo));
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-14.2: einziger Tag wird entfernt, das Foto hat keine Tags")
    void removesLastTag() {
        Photo photo = photoWithTags("Strand");

        photo.removeTag(new PhotoTag("Strand"));

        assertTrue(photo.tags().isEmpty());
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-14.3: bei 5 Tags einen entfernen und einen neuen zuweisen; wieder 5 Tags")
    void removeThenAssignAtLimit() {
        Photo photo = photoWithTags("a", "b", "c", "d", "e");

        photo.removeTag(new PhotoTag("c"));
        photo.assignTag(new PhotoTag("neu"));

        assertEquals(List.of("a", "b", "d", "e", "neu"), tagsOf(photo));
    }

    @Test
    @DisplayName("P-02: restore prüft die Tag-Regeln, 6 Tags werden abgelehnt")
    void restoreChecksTagRules() {
        assertThrows(TooManyTagsException.class, () -> photoWithTags("a", "b", "c", "d", "e", "f"));
    }

    @Test
    @DisplayName("AK-05.3: Titel mit 101 Zeichen ohne Emoji wird abgelehnt, alter Titel bleibt "
            + "(ersetzt AlbumTest#tooLongTitleKeepsOldTitle, CHANGE_REQUEST.md 6.1)")
    void rejectsTooLongTitle() {
        Photo photo = Photo.restore(PhotoId.newId(), hash(1), ImageFormat.JPEG, 1_000, "Alt", "");

        assertThrows(TitleTooLongException.class, () -> photo.describe("t".repeat(Photo.MAX_TITLE_LENGTH + 1), ""));
        assertEquals("Alt", photo.title());
    }
}
