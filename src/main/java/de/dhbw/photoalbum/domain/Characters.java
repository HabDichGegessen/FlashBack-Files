package de.dhbw.photoalbum.domain;

import java.text.BreakIterator;
import java.util.Locale;

/**
 * Einheitliche Zählweise für Texte in der Domäne (A-04, A-15, NFA-03): gezählt werden Zeichen, wie die Nutzerin sie
 * sieht, ein Emoji zählt als ein Zeichen. Genutzt von {@link AlbumName} und {@link Photo}.
 */
final class Characters {

    private Characters() {
    }

    /** Zählt sichtbare Zeichen (Grapheme), nicht UTF-16-Einheiten: „👨‍👩‍👧“ ist ein Zeichen. */
    static int count(String text) {
        BreakIterator characters = BreakIterator.getCharacterInstance(Locale.ROOT);
        characters.setText(text);
        int count = 0;
        while (characters.next() != BreakIterator.DONE) {
            count++;
        }
        return count;
    }
}
