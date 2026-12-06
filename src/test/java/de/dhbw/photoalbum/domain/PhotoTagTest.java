package de.dhbw.photoalbum.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Regeln für einen einzelnen Tag (CR-1.3, FA-13, NFA-03, A-19). Anzahl und Duplikat je Foto stehen in {@code PhotoTest}. */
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
        assertThrows(TagTooLongException.class, () -> new PhotoTag("t".repeat(PhotoTag.MAX_LENGTH + 1)));
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.7: leerer Tag (0 Zeichen) wird abgelehnt")
    void rejectsEmpty() {
        assertThrows(EmptyTagException.class, () -> new PhotoTag(""));
    }

    @Test
    @DisplayName("AK-13.10 (A-19): „ Strand “ wird zu „Strand“")
    void stripsWhitespace() {
        assertEquals("Strand", new PhotoTag(" Strand ").value());
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-13.11 (A-19): Tag nur aus Leerzeichen gilt als leer und wird abgelehnt")
    void rejectsBlank() {
        assertThrows(EmptyTagException.class, () -> new PhotoTag("   "));
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-13.12 (A-19): Tag aus genau 20 Emojis ist gültig")
    void acceptsMaxEmojis() {
        String tag = EMOJI.repeat(PhotoTag.MAX_LENGTH);
        assertEquals(tag, new PhotoTag(tag).value());
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-13.13 (A-19): Tag aus 21 Emojis wird abgelehnt")
    void rejectsTooManyEmojis() {
        assertThrows(TagTooLongException.class, () -> new PhotoTag(EMOJI.repeat(PhotoTag.MAX_LENGTH + 1)));
    }

    @Test
    @DisplayName("null wird wie ein leerer Tag abgelehnt")
    void rejectsNull() {
        assertThrows(EmptyTagException.class, () -> new PhotoTag(null));
    }

    @Test
    @DisplayName("FA-13: „Strand“ und „strand“ sind derselbe Tag; angezeigt wird die Eingabe")
    void equalIgnoringCase() {
        assertEquals(new PhotoTag("Strand"), new PhotoTag("strand"));
        assertEquals(new PhotoTag("Strand").hashCode(), new PhotoTag("STRAND").hashCode());
        assertEquals("Strand", new PhotoTag("Strand").value());
        assertNotEquals(new PhotoTag("Strand"), new PhotoTag("Sommer"));
    }
}
