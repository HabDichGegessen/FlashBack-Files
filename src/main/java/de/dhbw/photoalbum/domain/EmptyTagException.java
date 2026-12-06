package de.dhbw.photoalbum.domain;

/** FA-13, A-19 verletzt: Der Tag ist leer oder besteht nur aus Leerzeichen. */
public final class EmptyTagException extends DomainException {

    public EmptyTagException() {
        super("tag must not be empty");
    }
}
