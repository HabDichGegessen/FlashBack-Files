package de.dhbw.photoalbum.infrastructure;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Datenordner der App nach A-12: lokal und nicht synchronisiert. Windows {@code %LOCALAPPDATA%\PhotoAlbum}, macOS
 * {@code ~/Library/Application Support/PhotoAlbum}, alle anderen Systeme {@code ~/.photoalbum} (Festlegung zu #55).
 * Darunter liegen {@code albums/} und {@code photos/} (ARCHITECTURE.md Abschnitt 2).
 */
public final class DataDirectory {

    static final String APP_FOLDER = "PhotoAlbum";
    static final String OTHER_SYSTEMS_FOLDER = ".photoalbum";

    private DataDirectory() {
    }

    /** Datenordner für das laufende System. */
    public static Path forCurrentSystem() {
        return resolve(System.getProperty("os.name"), System.getenv(), Path.of(System.getProperty("user.home")));
    }

    /** Pfadwahl ohne Zugriff auf das System, damit sie für jedes Betriebssystem testbar ist. */
    static Path resolve(String osName, Map<String, String> environment, Path home) {
        Objects.requireNonNull(osName, "osName");
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(home, "home");
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.startsWith("windows")) {
            String localAppData = environment.get("LOCALAPPDATA");
            Path base = localAppData == null || localAppData.isBlank()
                    ? home.resolve("AppData").resolve("Local")
                    : Path.of(localAppData);
            return base.resolve(APP_FOLDER);
        }
        if (os.startsWith("mac")) {
            return home.resolve("Library").resolve("Application Support").resolve(APP_FOLDER);
        }
        return home.resolve(OTHER_SYSTEMS_FOLDER);
    }
}
