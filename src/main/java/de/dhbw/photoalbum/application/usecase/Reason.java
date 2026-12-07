package de.dhbw.photoalbum.application.usecase;

import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumName;
import de.dhbw.photoalbum.domain.Photo;
import de.dhbw.photoalbum.domain.PhotoTag;

/**
 * Grund für {@link Result#warning} und {@link Result#error} mit der Meldung für die Nutzerin.
 * Den Wortlaut legt das Team bei der Oberfläche fest (REQUIREMENTS Abschnitt 7, S6); vorgegeben ist nur
 * „Der Albumname darf nicht leer sein.“ (AK-06.2, AK-08.2). Grenzwerte kommen aus der Domäne, damit sie an
 * genau einer Stelle stehen (NFA-03). Tests prüfen den Grund, nicht den Text.
 */
public enum Reason {
    ALBUM_NAME_EMPTY("Der Albumname darf nicht leer sein."),
    ALBUM_NAME_TOO_LONG("Der Albumname darf höchstens %d Zeichen lang sein.", AlbumName.MAX_LENGTH),
    FILE_UNREADABLE("Die Datei konnte nicht gelesen werden."),
    FORMAT_NOT_SUPPORTED("Nur JPEG- und PNG-Bilder können hinzugefügt werden."),
    FILE_TOO_LARGE("Die Datei ist größer als %d MB.", Photo.MAX_SIZE_BYTES / (1024 * 1024)),
    DUPLICATE_PHOTO("Dieses Foto ist bereits im Album."),
    ALBUM_FULL("Das Album enthält bereits %d Fotos. Entferne zuerst ein Foto.", Album.MAX_PHOTOS),
    TITLE_TOO_LONG("Der Titel darf höchstens %d Zeichen lang sein.", Photo.MAX_TITLE_LENGTH),
    DESCRIPTION_TOO_LONG("Die Beschreibung darf höchstens %d Zeichen lang sein.", Photo.MAX_DESCRIPTION_LENGTH),
    /** AK-13.7, AK-13.11. */
    TAG_EMPTY("Der Tag darf nicht leer sein."),
    /** AK-13.6, AK-13.13. */
    TAG_TOO_LONG("Ein Tag darf höchstens %d Zeichen lang sein.", PhotoTag.MAX_LENGTH),
    /** AK-13.3. */
    TOO_MANY_TAGS("Ein Foto darf höchstens %d Tags haben.", Photo.MAX_TAGS),
    /** AK-13.8. */
    DUPLICATE_TAG("Das Foto hat diesen Tag schon."),
    SAVE_FAILED("Die Änderung konnte nicht gespeichert werden. Es wurde nichts verändert."),
    DELETE_FAILED("Das Album konnte nicht gelöscht werden. Es wurde nichts verändert."),
    LOAD_FAILED("Die Alben konnten nicht geladen werden."),
    ALBUM_NOT_FOUND("Das Album wurde nicht gefunden."),
    PHOTO_NOT_FOUND("Das Foto wurde nicht gefunden."),
    /** Hinweis an der Stelle eines nicht lesbaren Fotos beim Öffnen eines Albums (A-08, AK-07.2). */
    PHOTO_UNREADABLE("Dieses Foto kann nicht angezeigt werden."),
    /** Warnung: Löschen ausgeführt, eine Bildkopie bleibt bis zum nächsten Start (AK-09.3, AK-10.3). */
    IMAGE_DATA_NOT_FULLY_REMOVED("Nicht alle Bilddaten konnten entfernt werden.");

    private final String message;

    Reason(String template, Object... limits) {
        this.message = template.formatted(limits);
    }

    public String message() {
        return message;
    }
}
