# Changelog

Alle wichtigen Änderungen an Photo Album stehen in dieser Datei.
Das Format folgt [Keep a Changelog](https://keepachangelog.com/de/1.1.0/), die Versionsnummern folgen [Semantic Versioning](https://semver.org/lang/de/) (`MAJOR.MINOR.PATCH`).

## [Unreleased]

## [1.1.0] - 2026-12-07

Stand nach dem Change Request CR-1: Ein Foto kann in mehreren Alben liegen, seine Bilddatei ist dabei nur einmal gespeichert. Fotos lassen sich taggen und nach Tag filtern. Vorhandene Alben übernimmt die App beim ersten Start ohne Verlust; deshalb MINOR und nicht MAJOR.

### Added

- Foto in ein weiteres Album aufnehmen (FA-11, UC-08), ohne die Bilddatei ein zweites Mal zu speichern. Für das weitere Album gelten Duplikat-Verbot und Höchstzahl wie beim Hinzufügen (FA-03, FA-04).
- Tags zuweisen (FA-13, UC-10): bis zu 5 Tags je Foto mit je 1–20 Zeichen, jeder Tag nur einmal je Foto ohne Unterschied bei Groß- und Kleinschreibung. Leerzeichen am Anfang und Ende werden entfernt, ein Emoji zählt als ein Zeichen (A-19); gemeldet wird nur der erste Grund (A-22).
- Tag von einem Foto entfernen (FA-14, UC-10).
- Fotos des geöffneten Albums nach Tag filtern, mit Anzahl der Treffer (FA-15, UC-11). Der Tag wird aus den vorhandenen Tags gewählt, Groß- und Kleinschreibung zählen nicht, „Alle“ hebt den Filter auf (A-20, A-21).
- Migration beim Start: Albumdateien im alten Format werden auf Format Version 2 umgestellt; Titel und Beschreibungen bleiben erhalten (ADR-005, #87). Der Abgleich der Bildkopien läuft nur nach einer fehlerfreien Migration.
- Impact-Analyse, Plan und Rückblick des Change Request (CHANGE_REQUEST.md, #82–#84, #92), Whitebox-Tests mit Coverage je Schicht (#80, #81), Regressionstests (#89) und AI_USAGE Fall 5 (#91).

### Changed

- Ein Foto ist ein eigenes Objekt mit eigener Datei, Alben verweisen nur darauf (ADR-005 ersetzt ADR-002). Titel, Beschreibung und Tags gelten in allen Alben, in denen das Foto liegt (FA-05, AK-05.7).
- Foto hinzufügen: Liegt eine Datei mit demselben Inhalt schon als Foto in einem anderen Album, nimmt die App dieses Foto auf, statt eine zweite Kopie anzulegen (A-18).
- Foto entfernen und Album löschen: Ein Foto, das danach in keinem Album mehr liegt, wird mit seiner Bildkopie endgültig gelöscht; in anderen Alben bleibt es unverändert (FA-09, FA-10, A-17). Die Rückfragen weisen darauf hin.
- Die Use Cases laden und speichern ein Album über eine gemeinsame Stelle (`AlbumAccess`); das Verhalten ist unverändert (#85, docs/REFACTORING.md).
- REQUIREMENTS.md (Version 2) und ARCHITECTURE.md auf dem Stand des Change Request (#90).

### Fixed

- Ist eine Albumdatei defekt, löscht der Abgleich beim Start keine Bildkopien mehr. Bisher hielt er die Kopien dieses Albums für übrig und entfernte sie (NFA-04, #172).

### Known limitations

- Ist eine Albumdatei defekt oder nach einer gescheiterten Migration noch im alten Format, fehlt das Album ohne eigenen Hinweis in der Übersicht, und die App löscht keine Fotos ohne Album; der Grund steht im Log. In dieser Zeit lässt sich ein Album mit demselben Namen anlegen, nach der Migration gibt es den Namen dann zweimal (ARCHITECTURE.md Abschnitt 10, TESTING.md 11.3).
- Nach der Migration kann es mehrere Fotos mit gleichem Inhalt geben, weil vorher jedes Album eine eigene Kopie hatte; jedes behält seinen Titel. „Foto hinzufügen“ nimmt dann das Foto mit der kleinsten `PhotoId` (A-18).
- Die Ladezeit (NFA-01) ist nur vor dem Change Request gemessen; seitdem liest ein Album bis zu 100 Fotodateien statt einer Albumdatei. Die Messung ist noch nicht wiederholt (R-09, #73).
- Fotos werden ohne Vorschaubilder geladen, und für den Duplikat-Vergleich wird jede Bilddatei ganz gelesen.
- Usability-Test (NFA-05) steht noch aus (#74).
- Die KI-Funktion „Beschreibung vorschlagen“ ist nur entworfen, nicht implementiert.

## [1.0.0] - 2026-12-07

Alle Pflichtfunktionen (FA-01 bis FA-10), abgesichert durch Tests nach den Akzeptanzkriterien.

### Added

- Teststrategie und Traceability für die Akzeptanzkriterien sowie Domänen-, Use-Case-, Integrations- und Dateieingabe-Tests (#64, #67–#72, #152).
- Evaluation Set für den Entwurf der Funktion „Beschreibung vorschlagen“ (#75).
- Messung von NFA-01 auf dem Referenzgerät (A-14): Ein Album mit 100 Fotos nach A-10 ist in allen fünf Messungen nach höchstens 1,7 Sekunden vollständig angezeigt (Grenze 3 Sekunden, #73).

### Changed

- Dependabot aktualisiert JavaFX auf 21.0.13.1, Surefire auf 3.6.1, JaCoCo auf 0.8.16 sowie `actions/checkout` auf v7, `setup-java` auf v6 und `upload-artifact` auf v7.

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

[Unreleased]: https://github.com/HabDichGegessen/SoftwareEngineering/compare/v1.1.0...HEAD
[1.1.0]: https://github.com/HabDichGegessen/SoftwareEngineering/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/HabDichGegessen/SoftwareEngineering/compare/v0.1.0...v1.0.0
[0.1.0]: https://github.com/HabDichGegessen/SoftwareEngineering/releases/tag/v0.1.0
