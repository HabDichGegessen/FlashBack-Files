package de.dhbw.photoalbum.domain;

/** GR-05 (Titel) verletzt. */
public final class TitleTooLongException extends DomainException {

    public TitleTooLongException(int length, int max) {
        super("title has " + length + " characters, maximum is " + max);
    }
}
