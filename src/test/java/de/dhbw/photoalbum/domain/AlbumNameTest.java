package de.dhbw.photoalbum.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AlbumNameTest {

    @Test
    @DisplayName("A-04: führende und abschließende Leerzeichen werden entfernt")
    void stripsSurroundingWhitespace() {
        assertEquals("Ski", new AlbumName("  Ski  ").value());
    }

    @Test
    @Tag("grenze")
    @DisplayName("A-04: ein Zeichen ist die kürzeste gültige Namenslänge")
    void acceptsOneCharacter() {
        assertEquals("x", new AlbumName("x").value());
    }

    @Test
    @Tag("grenze")
    @DisplayName("A-04: 49 Zeichen sind gültig")
    void acceptsFortyNineCharacters() {
        String fortyNine = "a".repeat(49);
        assertEquals(fortyNine, new AlbumName(fortyNine).value());
    }

    @Test
    @Tag("grenze")
    @DisplayName("AK-06.3: genau 50 Zeichen sind erlaubt")
    void acceptsFiftyCharacters() {
        String fifty = "a".repeat(50);
        assertEquals(fifty, new AlbumName(fifty).value());
    }

    @Test
    @Tag("fehler")
    @DisplayName("AK-06.4 / AK-08.3: 51 Zeichen werden abgelehnt")
    void rejectsFiftyOneCharacters() {
        var e = assertThrows(InvalidAlbumNameException.class, () -> new AlbumName("a".repeat(51)));
        assertEquals(InvalidAlbumNameException.Reason.TOO_LONG, e.reason());
    }

    @Test
    @DisplayName("AK-06.2 / AK-08.2: nur Leerzeichen gilt als leer")
    void rejectsBlankName() {
        var e = assertThrows(InvalidAlbumNameException.class, () -> new AlbumName("   "));
        assertEquals(InvalidAlbumNameException.Reason.EMPTY, e.reason());
    }

    @Test
    @DisplayName("GR-01: null gilt als leer")
    void rejectsNull() {
        var e = assertThrows(InvalidAlbumNameException.class, () -> new AlbumName(null));
        assertEquals(InvalidAlbumNameException.Reason.EMPTY, e.reason());
    }

    @Test
    @Tag("grenze")
    @DisplayName("A-04: ein Emoji zählt als ein Zeichen")
    void countsEmojiAsOneCharacter() {
        String family = "👨‍👩‍👧"; // 👨‍👩‍👧
        String fifty = family + "a".repeat(49);
        assertEquals(fifty, new AlbumName(fifty).value());
        assertThrows(InvalidAlbumNameException.class, () -> new AlbumName(fifty + "a"));
    }

    @Test
    @DisplayName("A-06: freier Name bleibt unverändert")
    void keepsFreeName() {
        assertEquals("Ski", unique("Ski", "Urlaub"));
    }

    @Test
    @DisplayName("AK-06.5 / AK-08.4: vergebener Name bekommt „ 1“")
    void appendsOneToTakenName() {
        assertEquals("Urlaub 1", unique("Urlaub", "Urlaub"));
    }

    @Test
    @DisplayName("AK-06.6: Vergleich ohne Groß- und Kleinschreibung, gespeichert wie eingegeben")
    void comparesIgnoringCase() {
        assertEquals("urlaub 1", unique("urlaub", "Urlaub"));
    }

    @Test
    @DisplayName("AK-06.7: Zahl wird an den eingegebenen Namen angehängt")
    void appendsToEnteredName() {
        assertEquals("Urlaub 1 1", unique("Urlaub 1", "Urlaub", "Urlaub 1"));
    }

    @Test
    @DisplayName("AK-06.8 / AK-08.6: nächste freie Zahl")
    void usesNextFreeNumber() {
        assertEquals("Urlaub 2", unique("Urlaub", "Urlaub", "Urlaub 1"));
    }

    @Test
    @DisplayName("AK-06.9: 48 Zeichen + „ 1“ = genau 50 Zeichen sind erlaubt")
    void acceptsSuffixUpToFiftyCharacters() {
        String n = "a".repeat(48);
        assertEquals(n + " 1", unique(n, n));
    }

    @Test
    @DisplayName("AK-06.10 / AK-08.7: 49 Zeichen + „ 1“ = 51 Zeichen werden abgelehnt")
    void rejectsSuffixOverFiftyCharacters() {
        String n = "a".repeat(49);
        var e = assertThrows(InvalidAlbumNameException.class, () -> unique(n, n));
        assertEquals(InvalidAlbumNameException.Reason.TOO_LONG, e.reason());
    }

    @Test
    @DisplayName("AK-08.5: Umbenennen in den eigenen Namen ändert nichts (nur andere Alben zählen)")
    void renameToOwnNameKeepsName() {
        assertEquals("Urlaub", unique("Urlaub"));
    }

    private static String unique(String wanted, String... otherNames) {
        List<AlbumName> others = Arrays.stream(otherNames).map(AlbumName::new).toList();
        return new AlbumName(wanted).madeUniqueAmong(others).value();
    }
}
