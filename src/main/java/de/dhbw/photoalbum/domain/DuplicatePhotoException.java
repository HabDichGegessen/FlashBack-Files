package de.dhbw.photoalbum.domain;

/** GR-03 verletzt. */
public final class DuplicatePhotoException extends DomainException {

    public DuplicatePhotoException(ContentHash hash) {
        super("photo with hash " + hash.hex() + " is already in this album");
    }
}
