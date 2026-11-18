package de.dhbw.photoalbum.domain;

/** GR-02 verletzt. */
public final class AlbumFullException extends DomainException {

    public AlbumFullException(String albumName, int maxPhotos) {
        super("album '" + albumName + "' already contains " + maxPhotos + " photos");
    }
}
