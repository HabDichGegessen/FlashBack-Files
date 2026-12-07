package de.dhbw.photoalbum.domain;

/** FA-13 verletzt: Das Foto hat den Tag schon (ohne Unterschied bei Groß- und Kleinschreibung). */
public final class DuplicateTagException extends DomainException {

    public DuplicateTagException(PhotoTag tag) {
        super("photo already has tag '" + tag + "'");
    }
}
