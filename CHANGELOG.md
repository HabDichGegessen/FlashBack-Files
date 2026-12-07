# Changelog

Alle wichtigen Änderungen an Photo Album stehen in dieser Datei.
Das Format folgt [Keep a Changelog](https://keepachangelog.com/de/1.1.0/), die Versionsnummern folgen [Semantic Versioning](https://semver.org/lang/de/) (`MAJOR.MINOR.PATCH`).

## [Unreleased]

### Added

- Teststrategie und Traceability für die Akzeptanzkriterien sowie Domänen-, Use-Case-, Integrations- und Dateieingabe-Tests (#64, #67–#72, #152).
- Evaluation Set für den Entwurf der Funktion „Beschreibung vorschlagen“ (#75).
- Messung von NFA-01 auf dem Referenzgerät (A-14): Ein Album mit 100 Fotos nach A-10 ist in allen fünf Messungen nach höchstens 1,7 Sekunden vollständig angezeigt (Grenze 3 Sekunden, #73).

### Changed

- Dependabot aktualisiert JavaFX auf 21.0.13.1, Surefire auf 3.6.1, JaCoCo auf 0.8.16 sowie `actions/checkout` auf v7, `setup-java` auf v6 und `upload-artifact` auf v7.
- Die Use Cases laden und speichern ein Album über eine gemeinsame Stelle (`AlbumAccess`); das Verhalten ist unverändert (#85, docs/REFACTORING.md).

### Fixed

- Ist eine Albumdatei defekt, löscht der Abgleich beim Start keine Bildkopien mehr. Bisher hielt er die Kopien dieses Albums für übrig und entfernte sie (NFA-04, #172).

### Known limitations

- Fotos werden ohne Vorschaubilder geladen, und für den Duplikat-Vergleich wird jede Bilddatei ganz gelesen.
- Usability-Test (NFA-05) steht noch aus (#74).
- Die KI-Funktion „Beschreibung vorschlagen“ ist nur entworfen, nicht implementiert.

## [0.1.0] - 2026-12-05

Erster lauffähiger Kern: Alben und Fotos lassen sich lokal verwalten. Alle zehn funktionalen Anforderungen (FA-01 bis FA-10) sind umgesetzt.

### Added

- Album anlegen (FA-06, UC-01): Name nicht leer, höchstens 50 Zeichen; ist der Name vergeben, hängt die App eine Zahl an (A-06).
- Albenübersicht, alphabetisch nach deutscher Sortierung (A-16).
- Album umbenennen (FA-08, UC-03) mit denselben Regeln wie beim Anlegen.
- Album löschen nach Bestätigung, zusammen mit den Bildkopien (FA-09, UC-04, NFA-04).
- Album öffnen und Fotos ansehen (FA-07, UC-02); ein nicht lesbares Foto zeigt an seiner Stelle einen Hinweis.
- Foto hinzufügen (FA-01 bis FA-04, UC-05): nur JPEG und PNG bis 50 MB, erkannt am Dateiinhalt und nicht an der Endung; inhaltsgleiche Fotos werden im selben Album abgelehnt; höchstens 100 Fotos je Album. Gemeldet wird nur der erste Grund (A-13).
- Foto beschreiben (FA-05, UC-07): Titel bis 100 und Beschreibung bis 500 Zeichen, ein Emoji zählt als ein Zeichen (A-15).
- Foto aus dem Album entfernen nach Bestätigung (FA-10, UC-06); die Originaldatei bleibt unverändert (A-02).
- Lokale Datenablage im Anwendungsordner (A-12): eine JSON-Datei je Album und eine eigene Bildkopie je Foto und Album (ADR-002). Beim Start entfernt die App Kopien, die zu keinem Foto mehr gehören.
- Scheitert eine Aktion, bleibt der gespeicherte Stand unverändert und die App zeigt den Grund an (NFA-02, ADR-003).
- Oberfläche mit JavaFX im Stil des Logos „Flashback Files“.
- Build mit Maven Wrapper, CI mit GitHub Actions, Coverage-Report mit JaCoCo (ADR-004); Dependabot für Maven und GitHub Actions; Regeln für KI-Coding-Agents in `AGENTS.md`.

### Known limitations

- Die Ladezeit für ein Album mit 100 Fotos (NFA-01, höchstens 3 Sekunden) ist noch nicht gemessen (#73). Fotos werden ohne Vorschaubilder geladen, und für den Duplikat-Vergleich wird jede Bilddatei ganz gelesen.
- Der Usability-Test (NFA-05) steht noch aus (#74).
- Die Oberfläche hat keine automatischen Tests; sie ist nur von Hand geprüft. Integrationstests für Neustart und Löschen fehlen noch (#69, #70).
- Jedes Foto liegt mindestens doppelt auf der Festplatte, in mehreren Alben entsprechend öfter (ADR-002).
- Lässt sich beim Löschen eine Bildkopie nicht entfernen, bleibt sie bis zum nächsten Start liegen; die App zeigt dazu einen Hinweis (AK-09.3, AK-10.3).
- Die KI-Funktion „Beschreibung vorschlagen“ ist nur entworfen, nicht gebaut (Won't, ARCHITECTURE.md Abschnitt 11).
- Cloud, Login, Teilen von Alben oder Fotos, Chat und Bezahlen gehören nicht zum Auftrag und sind nicht enthalten.

[Unreleased]: https://github.com/HabDichGegessen/SoftwareEngineering/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/HabDichGegessen/SoftwareEngineering/releases/tag/v0.1.0
