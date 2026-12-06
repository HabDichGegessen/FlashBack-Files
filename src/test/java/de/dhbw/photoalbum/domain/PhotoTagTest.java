package de.dhbw.photoalbum.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Regeln für einen einzelnen Tag (CR-1.3, FA-13, NFA-03). Anzahl und Duplikat je Foto stehen in {@code PhotoTest}. */
class PhotoTagTest {

    /** Familien-Emoji: ein sichtbares Zeichen, aber 8 UTF-16-Einheiten (A-15). */
    private static final String EMOJI = "👨‍👩‍👧";

    @Test
    @Tag("grenze")
    @DisplayName("AK-13.4: Tag mit genau 1 Zeichen ist gültig")
    void acceptsOneCharacter() {
        assertEquals("a", new PhotoTag("a").value());
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-13.5: Tag mit genau 20 Zeichen ist gültig")
    void acceptsMaxLength() {
        String twenty = "t".repeat(PhotoTag.MAX_LENGTH);
        assertEquals(twenty, new PhotoTag(twenty).value());
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.6: Tag mit 21 Zeichen wird abgelehnt")
    void rejectsTooLong() {
        InvalidTagException e = assertThrows(InvalidTagException.class,
                () -> new PhotoTag("t".repeat(PhotoTag.MAX_LENGTH + 1)));
        assertEquals(InvalidTagException.Reason.TOO_LONG, e.reason());
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.7: leerer Tag (0 Zeichen) wird abgelehnt")
    void rejectsEmpty() {
        InvalidTagException e = assertThrows(InvalidTagException.class, () -> new PhotoTag(""));
        assertEquals(InvalidTagException.Reason.EMPTY, e.reason());
    }

    @Test
    @DisplayName("FA-13: „Strand“ und „strand“ sind derselbe Tag; angezeigt wird die Eingabe")
    void equalIgnoringCase() {
        assertEquals(new PhotoTag("Strand"), new PhotoTag("strand"));
        assertEquals(new PhotoTag("Strand").hashCode(), new PhotoTag("STRAND").hashCode());
        assertEquals("Strand", new PhotoTag("Strand").value());
        assertNotEquals(new PhotoTag("Strand"), new PhotoTag("Sommer"));
    }

    @Test
    @DisplayName("Teamentscheidung F-05 (wie A-04): Leerzeichen am Rand werden entfernt, nur Leerzeichen gilt als leer")
    void stripsWhitespace() {
        assertEquals("Strand", new PhotoTag("  Strand ").value());
        InvalidTagException e = assertThrows(InvalidTagException.class, () -> new PhotoTag("   "));
        assertEquals(InvalidTagException.Reason.EMPTY, e.reason());
    }

    @Test
    @DisplayName("Teamentscheidung F-06 (wie A-15): 20 Emojis sind gültig, 21 werden abgelehnt")
    void countsEmojiAsOneCharacter() {
        assertEquals(EMOJI.repeat(PhotoTag.MAX_LENGTH), new PhotoTag(EMOJI.repeat(PhotoTag.MAX_LENGTH)).value());
        assertThrows(InvalidTagException.class, () -> new PhotoTag(EMOJI.repeat(PhotoTag.MAX_LENGTH + 1)));
    }
}
