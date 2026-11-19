package de.dhbw.photoalbum.domain;

/** GR-04 (Größe) verletzt. */
public final class ImageTooLargeException extends DomainException {

    public ImageTooLargeException(long sizeBytes, long maxBytes) {
        super("image has " + sizeBytes + " bytes, maximum is " + maxBytes);
    }
}
