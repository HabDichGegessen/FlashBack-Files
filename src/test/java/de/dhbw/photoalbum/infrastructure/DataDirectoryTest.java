package de.dhbw.photoalbum.infrastructure;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Datenordner nach A-12: lokal und nicht synchronisiert. Geprüft wird nur die Pfadwahl je Betriebssystem, ohne
 * Dateisystem; Betriebssystem, Umgebung und Home-Verzeichnis werden übergeben.
 */
class DataDirectoryTest {

    private static final Path HOME = Path.of("home", "nutzer");

    @Test
    @DisplayName("A-12: Windows legt den Datenordner unter %LOCALAPPDATA%\\PhotoAlbum an")
    void windowsUsesLocalAppData() {
        Path localAppData = Path.of("C:", "Users", "nutzer", "AppData", "Local");

        Path result = DataDirectory.resolve("Windows 11", Map.of("LOCALAPPDATA", localAppData.toString()), HOME);

        assertEquals(localAppData.resolve("PhotoAlbum"), result);
    }

    @Test
    @DisplayName("A-12: Windows ohne LOCALAPPDATA nimmt AppData\\Local im Home-Verzeichnis")
    void windowsWithoutLocalAppDataUsesHome() {
        Path result = DataDirectory.resolve("Windows 11", Map.of(), HOME);

        assertEquals(HOME.resolve("AppData").resolve("Local").resolve("PhotoAlbum"), result);
    }

    @Test
    @DisplayName("A-12: macOS legt den Datenordner unter ~/Library/Application Support/PhotoAlbum an")
    void macUsesApplicationSupport() {
        Path result = DataDirectory.resolve("Mac OS X", Map.of(), HOME);

        assertEquals(HOME.resolve("Library").resolve("Application Support").resolve("PhotoAlbum"), result);
    }

    @Test
    @DisplayName("Linux und andere Systeme: ~/.photoalbum (Festlegung zu #55)")
    void otherSystemsUseHiddenFolderInHome() {
        assertEquals(HOME.resolve(".photoalbum"), DataDirectory.resolve("Linux", Map.of(), HOME));
        assertEquals(HOME.resolve(".photoalbum"), DataDirectory.resolve("FreeBSD", Map.of(), HOME));
    }
}
