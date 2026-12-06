package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.domain.AlbumFullException;
import de.dhbw.photoalbum.domain.DescriptionTooLongException;
import de.dhbw.photoalbum.domain.DomainException;
import de.dhbw.photoalbum.domain.DuplicatePhotoException;
import de.dhbw.photoalbum.domain.DuplicateTagException;
import de.dhbw.photoalbum.domain.ImageTooLargeException;
import de.dhbw.photoalbum.domain.InvalidAlbumNameException;
import de.dhbw.photoalbum.domain.InvalidTagException;
import de.dhbw.photoalbum.domain.PhotoNotFoundException;
import de.dhbw.photoalbum.domain.TitleTooLongException;
import de.dhbw.photoalbum.domain.TooManyTagsException;
import de.dhbw.photoalbum.domain.UnsupportedImageFormatException;

/**
 * Übersetzt fachliche Exceptions in einen {@link Reason} (ADR-003). Der switch hat keinen default-Zweig: Weil
 * DomainException sealed ist, prüft der Compiler, dass jede Regelverletzung einen Grund hat.
 */
final class ErrorTranslator {

    private ErrorTranslator() {
    }

    static Reason toReason(DomainException exception) {
        return switch (exception) {
            case InvalidAlbumNameException e -> e.reason() == InvalidAlbumNameException.Reason.EMPTY
                    ? Reason.ALBUM_NAME_EMPTY : Reason.ALBUM_NAME_TOO_LONG;
            case UnsupportedImageFormatException e -> Reason.FORMAT_NOT_SUPPORTED;
            case ImageTooLargeException e -> Reason.FILE_TOO_LARGE;
            case DuplicatePhotoException e -> Reason.DUPLICATE_PHOTO;
            case AlbumFullException e -> Reason.ALBUM_FULL;
            case TitleTooLongException e -> Reason.TITLE_TOO_LONG;
            case DescriptionTooLongException e -> Reason.DESCRIPTION_TOO_LONG;
            case PhotoNotFoundException e -> Reason.PHOTO_NOT_FOUND;
            case InvalidTagException e -> e.reason() == InvalidTagException.Reason.EMPTY
                    ? Reason.TAG_EMPTY : Reason.TAG_TOO_LONG;
            case TooManyTagsException e -> Reason.TOO_MANY_TAGS;
            case DuplicateTagException e -> Reason.DUPLICATE_TAG;
        };
    }
}
