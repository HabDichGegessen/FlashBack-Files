package de.dhbw.photoalbum.domain;

/** FA-13 verletzt: Der Tag ist länger als {@link PhotoTag#MAX_LENGTH} Zeichen. */
public final class TagTooLongException extends DomainException {

    public TagTooLongException(int length, int max) {
        super("tag has " + length + " characters, maximum is " + max);
    }
}
