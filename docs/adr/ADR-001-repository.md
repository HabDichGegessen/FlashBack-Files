# ADR-001: Speicher hinter Interfaces (Repository + Adapter)

**Status:** akzeptiert · 2026-10-22

**Kontext**
Die Geschäftsregeln sollen ohne Dateien und ohne Oberfläche testbar sein (NFA-03, Stakeholder S3). Gefordert ist lokale Datenhaltung im Dateisystem (Projektbeschreibung 6). Der Change Request in Block 6 berührt das Datenmodell (Projektbeschreibung 1).

**Entscheidung**
Port `AlbumRepository` in der Anwendung, Adapter `FileAlbumRepository` in der Infrastruktur, `InMemoryAlbumRepository` in den Tests. Gleiches Prinzip für `ImageInspector` (`FileImageInspector`) und `PhotoStorage` (`FilePhotoStorage`). Die Objekte werden an einer Stelle erzeugt und übergeben (Composition Root).

**Alternativen (verworfen)**
- Direkter Dateizugriff im Use Case – nur mit echten Dateien testbar; Anwendung hinge von der Infrastruktur ab (Abhängigkeit nach außen).
- Factory für die Repository-Auswahl – unnötig, die Auswahl muss nicht konfigurierbar sein; Composition Root reicht.

**Konsequenzen**
+ Unit-Tests ohne Dateisystem · + Speicher austauschbar · − drei Interfaces mehr · − Code zum Umwandeln Album ↔ Datei
