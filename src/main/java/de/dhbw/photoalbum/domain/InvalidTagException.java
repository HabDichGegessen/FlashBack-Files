package de.dhbw.photoalbum.domain;

/** FA-13 verletzt: Tag leer oder länger als {@link PhotoTag#MAX_LENGTH} Zeichen. */
public final class InvalidTagException extends DomainException {

    public enum Reason { EMPTY, TOO_LONG }

    private final Reason reason;

    public InvalidTagException(Reason reason, String rejectedTag) {
        super("invalid tag (" + reason + "): '" + rejectedTag + "'");
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
