package de.dhbw.photoalbum.domain;

/**
 * Oberklasse aller fachlichen Regelverletzungen. "sealed", damit der ErrorTranslator in der
 * Anwendungsschicht per switch alle Fälle abdecken muss: Kommt eine neue Regel dazu, meckert der Compiler
 * (ADR-002).
 */
public abstract sealed class DomainException extends RuntimeException
        permits InvalidAlbumNameException, AlbumFullException, DuplicatePhotoException,
        UnsupportedImageFormatException, ImageTooLargeException, TitleTooLongException,
        DescriptionTooLongException, PhotoNotFoundException, EmptyTagException, TagTooLongException,
        TooManyTagsException, DuplicateTagException {

    protected DomainException(String message) {
        super(message);
    }
}
