package de.dhbw.photoalbum.domain;

import java.text.BreakIterator;
import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Albumname nach GR-01 und A-04: nach Entfernen führender und abschließender Leerzeichen 1 bis 50 Zeichen.
 * Gezählt werden Zeichen, wie die Nutzerin sie sieht: ein Emoji zählt als ein Zeichen.
 * Wer ein AlbumName-Objekt hat, hat einen gültigen Namen. Die Regel steht deshalb nur hier.
 */
public record AlbumName(String value) {

    public static final int MAX_LENGTH = 50;

    public AlbumName {
        String trimmed = value == null ? "" : value.strip();
        if (trimmed.isEmpty()) {
            throw new InvalidAlbumNameException(InvalidAlbumNameException.Reason.EMPTY, value);
        }
        if (characterCount(trimmed) > MAX_LENGTH) {
            throw new InvalidAlbumNameException(InvalidAlbumNameException.Reason.TOO_LONG, value);
        }
        value = trimmed;
    }

    /**
     * A-06: Gibt es den Namen unter den anderen Alben schon (ohne Unterscheidung von Groß- und
     * Kleinschreibung), wird „ 1“ angehängt, sonst die nächste freie Zahl („Urlaub 2“). Die Zahl kommt an
     * den eingegebenen Namen („Urlaub 1“ → „Urlaub 1 1“). Wäre der Name dann länger als 50 Zeichen,
     * wird er mit {@link InvalidAlbumNameException.Reason#TOO_LONG} abgelehnt.
     *
     * @param otherNames Namen der anderen Alben; beim Umbenennen ohne den bisherigen Namen dieses Albums
     */
    public AlbumName madeUniqueAmong(Collection<AlbumName> otherNames) {
        Objects.requireNonNull(otherNames, "otherNames");
        Set<String> taken = otherNames.stream().map(AlbumName::comparisonKey).collect(Collectors.toSet());
        if (!taken.contains(comparisonKey())) {
            return this;
        }
        int number = 1;
        while (taken.contains(comparisonKey(value + " " + number))) {
            number++;
        }
        return new AlbumName(value + " " + number);
    }

    private String comparisonKey() {
        return comparisonKey(value);
    }

    private static String comparisonKey(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    /** Zählt sichtbare Zeichen (Grapheme), nicht UTF-16-Einheiten: „👨‍👩‍👧“ ist ein Zeichen. */
    private static int characterCount(String text) {
        BreakIterator characters = BreakIterator.getCharacterInstance(Locale.ROOT);
        characters.setText(text);
        int count = 0;
        while (characters.next() != BreakIterator.DONE) {
            count++;
        }
        return count;
    }

    @Override
    public String toString() {
        return value;
    }
}
