package de.dhbw.photoalbum.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContentHashTest {

    @Test
    @Tag("normal")
    @DisplayName("AK-03.4 (A-05): SHA-256 in Großbuchstaben wird klein gespeichert, gleicher Inhalt bleibt gleich")
    void normalizesUpperCaseHex() {
        String upper = "AB".repeat(32);

        ContentHash hash = new ContentHash(upper);

        assertEquals("ab".repeat(32), hash.hex());
        assertEquals(new ContentHash("ab".repeat(32)), hash);
    }

    @Test
    @Tag("fehler")
    @DisplayName("Whitebox (ContentHash): null wird abgelehnt")
    void rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new ContentHash(null));
    }

    @Test
    @Tag("grenze")
    @DisplayName("Whitebox (ContentHash): 63 Hex-Zeichen sind kein SHA-256")
    void rejectsSixtyThreeHexCharacters() {
        assertThrows(IllegalArgumentException.class, () -> new ContentHash("a".repeat(63)));
    }

    @Test
    @Tag("fehler")
    @DisplayName("Whitebox (ContentHash): 64 Zeichen mit Nicht-Hex-Zeichen werden abgelehnt")
    void rejectsNonHexCharacter() {
        assertThrows(IllegalArgumentException.class, () -> new ContentHash("g" + "a".repeat(63)));
    }
}
