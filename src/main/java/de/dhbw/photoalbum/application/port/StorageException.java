package de.dhbw.photoalbum.application.port;

/** Technischer Fehler beim Lesen oder Schreiben des App-Datenordners. Wird im Use Case zu {@code Result.error(SAVE_FAILED)} (NFA-02). */
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
