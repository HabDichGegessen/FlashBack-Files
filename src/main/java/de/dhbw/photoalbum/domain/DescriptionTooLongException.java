package de.dhbw.photoalbum.domain;

/** GR-05 (Beschreibung) verletzt. */
public final class DescriptionTooLongException extends DomainException {

    public DescriptionTooLongException(int length, int max) {
        super("description has " + length + " characters, maximum is " + max);
    }
}
