package de.dhbw.photoalbum.domain;

/** Foto-ID gehört nicht (mehr) zu diesem Album. */
public final class PhotoNotFoundException extends DomainException {

    public PhotoNotFoundException(PhotoId photoId) {
        super("photo " + photoId + " not found in album");
    }
}
