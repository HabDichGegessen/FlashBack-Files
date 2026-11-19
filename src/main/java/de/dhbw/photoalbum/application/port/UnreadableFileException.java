package de.dhbw.photoalbum.application.port;

/** Die gewählte Datei existiert nicht oder ist nicht lesbar. Wird im Use Case zu {@code Result.error(FILE_UNREADABLE)} (FA-02, AK-02.3). */
public class UnreadableFileException extends RuntimeException {

    public UnreadableFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
