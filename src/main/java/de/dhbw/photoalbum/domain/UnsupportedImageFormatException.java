package de.dhbw.photoalbum.domain;

/** GR-04 (Format) verletzt. */
public final class UnsupportedImageFormatException extends DomainException {

    public UnsupportedImageFormatException(ImageFormat format) {
        super("unsupported image format: " + format);
    }
}
