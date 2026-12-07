package de.dhbw.photoalbum.domain;

/** FA-13 verletzt: Das Foto hat schon {@link Photo#MAX_TAGS} Tags. */
public final class TooManyTagsException extends DomainException {

    public TooManyTagsException(int max) {
        super("photo already has " + max + " tags");
    }
}
