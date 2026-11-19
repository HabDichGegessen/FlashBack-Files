package de.dhbw.photoalbum.domain;

/**
 * Vom ImageInspector erkanntes Format (anhand der Dateisignatur, nicht der Endung, AK-02.4).
 * Welche Formate erlaubt sind, entscheidet {@link Photo#ALLOWED_FORMATS}, nicht dieses Enum.
 */
public enum ImageFormat {
    JPEG("jpg"),
    PNG("png"),
    UNKNOWN("bin");

    private final String fileExtension;

    ImageFormat(String fileExtension) {
        this.fileExtension = fileExtension;
    }

    public String fileExtension() {
        return fileExtension;
    }
}
