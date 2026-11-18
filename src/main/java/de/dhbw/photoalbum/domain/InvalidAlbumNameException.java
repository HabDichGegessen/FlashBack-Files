package de.dhbw.photoalbum.domain;

/** GR-01 verletzt. */
public final class InvalidAlbumNameException extends DomainException {

    public enum Reason { EMPTY, TOO_LONG }

    private final Reason reason;

    public InvalidAlbumNameException(Reason reason, String rejectedName) {
        super("invalid album name (" + reason + "): '" + rejectedName + "'");
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
