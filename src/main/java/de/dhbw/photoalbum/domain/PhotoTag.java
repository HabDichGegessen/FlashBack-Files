package de.dhbw.photoalbum.domain;

import java.util.Locale;

/**
 * Tag an einem Foto (CR-1.3, FA-13, NFA-03): nach Entfernen führender und abschließender Leerzeichen 1 bis 20
 * Zeichen. Zwei Tags sind gleich, wenn sie sich nur in Groß- und Kleinschreibung unterscheiden („Strand“ =
 * „strand“). Angezeigt wird der Tag so, wie er eingegeben wurde.
 *
 * <p>Heißt nicht {@code Tag} wie in CHANGE_REQUEST.md 5.2 vorgeschlagen, weil die Tests JUnits {@code @Tag}
 * importieren und sich die Namen im Paket {@code domain} sonst überdecken.
 *
 * <p>A-19 (CHANGE_REQUEST.md Abschnitt 4): Leerzeichen am Rand werden entfernt, ein Tag nur aus Leerzeichen ist
 * leer, ein Emoji zählt als ein Zeichen ({@link Characters}); einheitlich mit A-04 und A-15.
 */
public record PhotoTag(String value) {

    public static final int MAX_LENGTH = 20;

    public PhotoTag {
        String trimmed = value == null ? "" : value.strip();
        if (trimmed.isEmpty()) {
            throw new EmptyTagException();
        }
        int length = Characters.count(trimmed);
        if (length > MAX_LENGTH) {
            throw new TagTooLongException(length, MAX_LENGTH);
        }
        value = trimmed;
    }

    private String comparisonKey() {
        return value.toLowerCase(Locale.ROOT);
    }

    /** FA-13: Gleichheit ohne Unterschied bei Groß- und Kleinschreibung. */
    @Override
    public boolean equals(Object other) {
        return other instanceof PhotoTag tag && comparisonKey().equals(tag.comparisonKey());
    }

    @Override
    public int hashCode() {
        return comparisonKey().hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}
