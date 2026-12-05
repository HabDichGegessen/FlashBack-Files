# Testkonzept – Photo Album

Dieses Dokument beschreibt die Teststrategie und die Umsetzung der Akzeptanzkriterien aus [REQUIREMENTS.md](REQUIREMENTS.md). Die KI-Funktion ist gemäß [ARCHITECTURE.md, Abschnitt 11](ARCHITECTURE.md#11-ki-komponente) nur entworfen und nicht implementiert.

## 1. Teststrategie

| Stufe | Zweck und Umfang |
|---|---|
| Unit | Domänenregeln und Use Cases ohne Oberfläche oder Dateisystem; Fakes `InMemoryAlbumRepository`, `FakeImageInspector` und `FakePhotoStorage` (ADR-001). Regeltests sollen unter 30 Sekunden laufen (NFA-03). |
| Integration | Use Cases mit den echten Datei-Adaptern in isolierten `@TempDir`-Verzeichnissen. |
| System | App-Abläufe über die Oberfläche; manuell und mit Beobachtungen protokolliert. |
| Abnahme | Akzeptanzkriterien gegen die fachlichen Abläufe prüfen. |

Verwendet werden JUnit 5 und JaCoCo; Voraussetzung ist JDK 21 mit `JAVA_HOME` auf dieses JDK. Die komplette Testsuite samt Coverage-Bericht läuft mit:

```powershell
.\mvnw.cmd verify
```

Auf Linux/macOS lautet der entsprechende Befehl `./mvnw verify`. Der JaCoCo-Bericht liegt nach erfolgreichem `verify` unter `target/site/jacoco/index.html`. Jeder automatisierte Akzeptanztest nennt seine AK-ID im Testnamen oder in `@DisplayName`; Fehlerfälle prüfen zusätzlich den unveränderten gespeicherten Zustand.

## 2. Blackbox-Verfahren

### 2.1 Äquivalenzklassen und Grenzwertanalyse

Die Längen werden nach dem Entfernen der Leerzeichen am Rand gezählt. Emojis zählen gemäß A-04/A-15 als ein Zeichen. Bei doppelten Albumnamen wird „ 1“ bzw. die nächste freie Zahl angehängt; wird dadurch die Obergrenze überschritten, wird abgelehnt (A-06).

| Regel | Grenze/Werte | Erwartetes Ergebnis | Testmethode |
|---|---|---|---|
| Albumname | 0 (leer oder nur Leerzeichen) | abgelehnt, kein Album gespeichert | `AlbumNameTest.rejectsBlankName`, `CreateAlbumUseCaseTest.rejectsBlankName` |
| Albumname | 1 | gültig | `AlbumNameTest.acceptsOneCharacter` |
| Albumname | 49 | gültig | `AlbumNameTest.acceptsFortyNineCharacters` |
| Albumname | 50 | gültig | `AlbumNameTest.acceptsFiftyCharacters` |
| Albumname | 51 | abgelehnt; Zustand unverändert | `AlbumNameTest.rejectsFiftyOneCharacters`, `CreateAlbumUseCaseTest.rejectsFiftyOneCharacters` |
| Albumname | `" Party "`; Emoji | getrimmt gültig; Emoji zählt als ein Zeichen | `AlbumNameTest.stripsSurroundingWhitespace`, `AlbumNameTest.countsEmojiAsOneCharacter` |
| Albumname doppelt | 48 Zeichen + „ 1“ = 50 | angelegt | `AlbumNameTest.acceptsSuffixUpToFiftyCharacters`, `CreateAlbumUseCaseTest.acceptsSuffixAtFiftyCharacterLimit` |
| Albumname doppelt | 49 Zeichen + „ 1“ = 51 | abgelehnt; gespeicherte Namen unverändert | `AlbumNameTest.rejectsSuffixOverFiftyCharacters`, `CreateAlbumUseCaseTest.rejectsSuffixOverFiftyCharacters` |
| Albumname doppelt | gleiche Schreibweise, andere Groß-/Kleinschreibung, Zahl im Namen, nächste freie Zahl | eindeutiger Name gemäß A-06 | `AlbumNameTest.comparesIgnoringCase`, `AlbumNameTest.appendsToEnteredName`, `AlbumNameTest.usesNextFreeNumber`, entsprechende Tests in `CreateAlbumUseCaseTest` |
| Fotos je Album | 99 → 100 | das 100. Foto wird angenommen | `AlbumTest.acceptsHundredthPhoto`, `AddPhotoUseCaseTest.acceptsHundredthPhoto` |
| Fotos je Album | 100 → 101 | abgelehnt; Album bleibt bei 100 | `AlbumTest.rejectsHundredAndFirstPhoto`, `AddPhotoUseCaseTest.rejectsWhenAlbumIsFull` |
| Titel | 0, 1, 99, 100 Zeichen | gültig; optionaler leerer Titel bleibt leer | `PhotoTest.acceptsEmptyTitleAndDescription`, `PhotoTest.acceptsValuesInsideTitleAndDescriptionBoundaries`, `PhotoTest.acceptsHundredCharacterTitle` |
| Titel | 101 Zeichen | abgelehnt; alter Titel bleibt erhalten | `PhotoTest.rejectsTitleWithTooManyEmojis`, `AlbumTest.tooLongTitleKeepsOldTitle` |
| Beschreibung | 0, 1, 499, 500 Zeichen | gültig; Titel bleibt unverändert | `PhotoTest.acceptsEmptyTitleAndDescription`, `PhotoTest.acceptsValuesInsideTitleAndDescriptionBoundaries`, `PhotoTest.acceptsFiveHundredCharacterDescription` |
| Beschreibung | 501 Zeichen | abgelehnt; vorheriger Titel und Beschreibung bleiben erhalten | `PhotoTest.rejectsTooLongDescriptionAtomically`, `DescribePhotoUseCaseTest.rejectsTooLongDescription` |

### 2.2 Entscheidungstabelle „Foto hinzufügen“

Die Bedingungen werden in der Reihenfolge aus A-13 geprüft. Nur der erste Fehler wird gemeldet. „–“ bedeutet, dass die Prüfung nach einem vorherigen Fehler nicht mehr stattfindet.

| Bedingung/Ergebnis | R1 | R2 | R3 | R4 | R5 | R6 | R7 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Datei lesbar | Nein | Ja | Ja | Ja | Ja | Ja | Ja |
| Format JPEG/PNG | – | Nein | Ja | Ja | Ja | Ja | Ja |
| höchstens 50 MB | – | – | Nein | Ja | Ja | Ja | Ja |
| Inhalt noch nicht im Album | – | – | – | Nein | Ja | Ja | Ja |
| Album hat weniger als 100 Fotos | – | – | – | – | Nein | Ja | Ja |
| Speichern klappt | – | – | – | – | – | Nein | Ja |
| Ergebnis | nicht lesbar | Formatfehler | zu groß | Duplikat | Album voll | Speicherfehler | Foto hinzugefügt |
| Album unverändert | Ja | Ja | Ja | Ja | Ja | Ja | – |
| Testmethode | `rejectsUnreadableFile` | `rejectsUnsupportedFormat` | `rejectsOneByteOverFiftyMegabytes` | `rejectsDuplicateWithOtherFileName` | `rejectsWhenAlbumIsFull` | `saveFailureLeavesNoTrace` | `addsValidPhoto` |
| AK | AK-02.3 | AK-02.2, AK-02.4, AK-02.7 | AK-02.6 | AK-03.2, AK-03.4 | AK-04.3 | AK-NFA-02.1 | AK-02.1, AK-03.1, AK-04.1 |

Zusätzliche Reihenfolgefälle: PDF mit 60 MB ergibt nur den Formatfehler (AK-02.8); bei vollem Album mit Duplikat wird nur das Duplikat gemeldet (A-13). Siehe `AddPhotoUseCaseTest.reportsFormatBeforeSize` und `AddPhotoUseCaseTest.reportsDuplicateBeforeFullAlbum`.

## 3. Traceability: Akzeptanzkriterium → Test

„Offen/manuell“ bedeutet, dass der Test noch am echten UI bzw. auf dem festgelegten Gerät durchgeführt und protokolliert werden muss; es ist kein bestandenes Ergebnis.

| AK | Verfahren | Testmethode / Status |
|---|---|---|
| AK-01.1 | Systemtest | manuell offen: Dateiauswahl aus geöffnetem Album |
| AK-01.2 | Systemtest | manuell offen: in der Übersicht wird keine Fotoaktion angeboten |
| AK-02.1 | Entscheidungstabelle | `AddPhotoUseCaseTest.addsValidPhoto` |
| AK-02.2 | Entscheidungstabelle | `AddPhotoUseCaseTest.rejectsUnsupportedFormat` |
| AK-02.3 | Entscheidungstabelle, Security | `AddPhotoUseCaseTest.rejectsUnreadableFile`, `FileInputSecurityTest.rejectsMissingFile` |
| AK-02.4 | Entscheidungstabelle, Security | `FileImageInspectorTest.textFileWithJpgExtensionIsUnknown`, `FileInputSecurityTest.rejectsTextRenamedAsJpg` |
| AK-02.5 | Grenzwertanalyse | `AddPhotoUseCaseTest.acceptsExactlyFiftyMegabytes`, `PhotoTest.acceptsExactlyMaxSize` |
| AK-02.6 | Grenzwertanalyse, Security | `AddPhotoUseCaseTest.rejectsOneByteOverFiftyMegabytes`, `FileInputSecurityTest.rejectsSparsePngOverMaximumSize` |
| AK-02.7 | Äquivalenzklasse | `PhotoTest.rejectsUnknownFormat`, `FileInputSecurityTest.rejectsGifFile` |
| AK-02.8 | Entscheidungstabelle | `PhotoTest.reportsFormatBeforeSize`, `AddPhotoUseCaseTest.reportsFormatBeforeSize` |
| AK-03.1 | Entscheidungstabelle | `AddPhotoUseCaseTest.addsValidPhoto` |
| AK-03.2 | Entscheidungstabelle, Integration | `AlbumTest.rejectsDuplicateContent`, `Block5IntegrationTest.duplicateIsDetectedAfterRestart` |
| AK-03.3 | Äquivalenzklasse | `AlbumTest.allowsSameContentInOtherAlbum`, `AddPhotoUseCaseTest.allowsSamePhotoInOtherAlbum` |
| AK-03.4 | Entscheidungstabelle | `FileImageInspectorTest.hashDependsOnContentOnly`, `AddPhotoUseCaseTest.rejectsDuplicateWithOtherFileName` |
| AK-04.1 | Äquivalenzklasse | `AlbumTest.addsPhotoAtTheEnd`, `AddPhotoUseCaseTest.addsValidPhoto` |
| AK-04.2 | Grenzwertanalyse | `AlbumTest.acceptsHundredthPhoto`, `AddPhotoUseCaseTest.acceptsHundredthPhoto` |
| AK-04.3 | Grenzwertanalyse | `AlbumTest.rejectsHundredAndFirstPhoto`, `AddPhotoUseCaseTest.rejectsWhenAlbumIsFull` |
| AK-05.1 | Äquivalenzklasse | `DescribePhotoUseCaseTest.storesTitle` |
| AK-05.2 | Grenzwertanalyse | `PhotoTest.acceptsHundredCharacterTitle`, `DescribePhotoUseCaseTest.acceptsTitleWithMaxLength` |
| AK-05.3 | Grenzwertanalyse | `PhotoTest.rejectsTitleWithTooManyEmojis`, `DescribePhotoUseCaseTest.rejectsTooLongTitle` |
| AK-05.4 | Äquivalenzklasse | `PhotoTest.acceptsEmptyTitleAndDescription`, `DescribePhotoUseCaseTest.clearsTitleAndDescription` |
| AK-05.5 | Grenzwertanalyse | `PhotoTest.acceptsFiveHundredCharacterDescription`, `DescribePhotoUseCaseTest.acceptsDescriptionWithMaxLength` |
| AK-05.6 | Grenzwertanalyse | `PhotoTest.rejectsTooLongDescriptionAtomically`, `DescribePhotoUseCaseTest.rejectsTooLongDescription` |
| AK-06.1 | Äquivalenzklasse | `CreateAlbumUseCaseTest.createsAlbum`, `ShowAlbumUseCaseTest.listsAllAlbums` |
| AK-06.2 | Äquivalenzklasse | `AlbumNameTest.rejectsBlankName`, `CreateAlbumUseCaseTest.rejectsBlankName` |
| AK-06.3 | Grenzwertanalyse | `AlbumNameTest.acceptsFiftyCharacters`, `CreateAlbumUseCaseTest.acceptsFiftyCharacters` |
| AK-06.4 | Grenzwertanalyse | `AlbumNameTest.rejectsFiftyOneCharacters`, `CreateAlbumUseCaseTest.rejectsFiftyOneCharacters` |
| AK-06.5 | Äquivalenzklasse | `AlbumNameTest.appendsOneToTakenName`, `CreateAlbumUseCaseTest.appendsOneToTakenName` |
| AK-06.6 | Äquivalenzklasse | `AlbumNameTest.comparesIgnoringCase`, `CreateAlbumUseCaseTest.comparesTakenNameIgnoringCase` |
| AK-06.7 | Äquivalenzklasse | `AlbumNameTest.appendsToEnteredName`, `CreateAlbumUseCaseTest.appendsSuffixToEnteredName` |
| AK-06.8 | Äquivalenzklasse | `AlbumNameTest.usesNextFreeNumber`, `CreateAlbumUseCaseTest.usesNextFreeNumberAmongAllAlbums` |
| AK-06.9 | Grenzwertanalyse | `AlbumNameTest.acceptsSuffixUpToFiftyCharacters`, `CreateAlbumUseCaseTest.acceptsSuffixAtFiftyCharacterLimit` |
| AK-06.10 | Grenzwertanalyse | `AlbumNameTest.rejectsSuffixOverFiftyCharacters`, `CreateAlbumUseCaseTest.rejectsSuffixOverFiftyCharacters` |
| AK-07.1 | System-/Use-Case-Test | `ShowAlbumUseCaseTest.opensAlbumWithAllPhotos` |
| AK-07.2 | System-/Use-Case-Test | `ShowAlbumUseCaseTest.unreadablePhotoGetsHint` |
| AK-08.1 | Äquivalenzklasse | `RenameAlbumUseCaseTest.renamesAlbum`, `AlbumTest.renameKeepsPhotos` |
| AK-08.2 | Äquivalenzklasse | `AlbumNameTest.rejectsBlankName`, `RenameAlbumUseCaseTest.rejectsBlankName` |
| AK-08.3 | Grenzwertanalyse | `AlbumNameTest.rejectsFiftyOneCharacters`, `RenameAlbumUseCaseTest.rejectsFiftyOneCharacters` |
| AK-08.4 | Äquivalenzklasse | `AlbumNameTest.appendsOneToTakenName`, `RenameAlbumUseCaseTest.appendsOneToTakenName` |
| AK-08.5 | Äquivalenzklasse | `AlbumNameTest.renameToOwnNameKeepsName`, `RenameAlbumUseCaseTest.renameToOwnNameKeepsName` |
| AK-08.6 | Äquivalenzklasse | `AlbumNameTest.usesNextFreeNumber`, `RenameAlbumUseCaseTest.usesNextFreeNumber` |
| AK-08.7 | Grenzwertanalyse | `AlbumNameTest.rejectsSuffixOverFiftyCharacters`, `RenameAlbumUseCaseTest.rejectsSuffixOverFiftyCharacters` |
| AK-09.1 | Integrationstest | `Block5IntegrationTest.deletingAlbumRemovesOnlyItsCopies`, `DeleteAlbumUseCaseTest.deletesAlbumWithItsCopies` |
| AK-09.2 | Systemtest | manuell offen: Löschbestätigung abbrechen; Zustand muss unverändert bleiben |
| AK-09.3 | Use-Case-/Integrationstest | `DeleteAlbumUseCaseTest.warnsWhenOneCopyCannotBeDeleted` |
| AK-09.4 | Use-Case-/Integrationstest | `DeleteAlbumUseCaseTest.leftoverCopyIsRemovedOnNextStart`, `CleanUpCopiesUseCaseTest.removesCopyOfDeletedAlbum` |
| AK-10.1 | Use-Case-Test | `RemovePhotoUseCaseTest.removesPhotoAndItsCopy` |
| AK-10.2 | Systemtest | manuell offen: Entfernen abbrechen; Album muss unverändert bleiben |
| AK-10.3 | Use-Case-Test | `RemovePhotoUseCaseTest.warnsWhenCopyCannotBeDeleted` |
| AK-10.4 | Use-Case-Test | `RemovePhotoUseCaseTest.leftoverCopyIsRemovedOnNextStart`, `CleanUpCopiesUseCaseTest.removesCopyOfRemovedPhoto` |
| AK-NFA-02.1 | Entscheidungstabelle | `AddPhotoUseCaseTest.saveFailureLeavesNoTrace` |
| AK-KS-01.1 | manueller Systemtest | offen: Netzwerkverkehr unter Windows mit Ressourcenmonitor aufzeichnen |

## 4. Unit-Tests

Domänenregeln werden in `AlbumNameTest`, `AlbumTest` und `PhotoTest` ohne Oberfläche geprüft. Use Cases verwenden die Testadapter `InMemoryAlbumRepository`, `FakeImageInspector` und `FakePhotoStorage`; ihre Tests liegen in `src/test/java/de/dhbw/photoalbum/application/`. Ein Fehlerfall prüft sowohl den fachlichen Fehler bzw. das `Result` als auch, dass keine ungewollte Änderung gespeichert wurde. Die Testmethoden stehen vollständig in der Traceability-Tabelle in Abschnitt 3.

## 5. Integrations- und Systemtests

Die Integrationstests verwenden echte Datei-Adapter mit JUnit-`@TempDir` und synthetische JPEG-/PNG-Fixtures aus `src/test/resources/images/`:

| Fachliche Frage | Methode | Prüfergebnis |
|---|---|---|
| Bleiben Albumname, zwei Fotos, Titel und Bildkopien nach erneutem Erzeugen der Adapter erhalten? | `Block5IntegrationTest.albumAndCopiesSurviveRestart` | Persistierte Metadaten und lesbare Kopien nach Neustart |
| Wird gleicher Bildinhalt nach einem Neustart weiter als Duplikat erkannt? | `Block5IntegrationTest.duplicateIsDetectedAfterRestart` | `DUPLICATE_PHOTO`, ein Foto gespeichert |
| Werden beim Löschen von Album A nur dessen Kopien entfernt, während Album B und dessen Kopien erhalten bleiben? | `Block5IntegrationTest.deletingAlbumRemovesOnlyItsCopies` | Album A fehlt; Album B und dessen Kopien bleiben lesbar |

Die Ablage der Kopien ist flach unter `photos/<photoId>.jpg|png`; es gibt keinen Albumordner (ARCHITECTURE.md, Abschnitt 2). Die Integrationsprüfung verifiziert Ergebnisse über Repository und `PhotoStorage`, nicht über fest codierte Pfade oder Bilddaten. Ein eigenständiges Akzeptanzkriterium für „Neustart“ ist in REQUIREMENTS.md nicht nummeriert; der Persistenztest prüft die fachliche Frage zu AK-03.2.

Manuelle Systemtests, noch auszuführen:

| Ablauf | Erwartet | Ergebnis |
|---|---|---|
| Geöffnetes Album → „Foto hinzufügen“ | Dateiauswahl wird angeboten (AK-01.1) | offen |
| Albenübersicht ohne geöffnetes Album | Fotoaktion wird nicht angeboten (AK-01.2) | offen |
| Album löschen / Foto entfernen: Bestätigungsdialog abbrechen | Album bzw. Foto bleibt unverändert (AK-09.2, AK-10.2) | offen |
| App starten, Album anlegen, Foto hinzufügen, beschreiben, entfernen und Album löschen; Netzwerkaktivität in `resmon.exe` beobachten | keine Verbindung der App zu einem externen Dienst (AK-KS-01.1) | offen |

## 6. Security-Tests für Dateieingaben

Die Tests laufen mit `FileImageInspector`, `FileAlbumRepository` und `FilePhotoStorage`. Abgelehnte Eingaben dürfen den Albumstand nicht ändern oder neue Bildkopien hinterlassen.

| Eingabe | Erwartung | Testmethode |
|---|---|---|
| Textdatei mit Endung `.jpg` | Formatfehler; Album unverändert | `FileInputSecurityTest.rejectsTextRenamedAsJpg` |
| GIF-Datei | Formatfehler; Album unverändert | `FileInputSecurityTest.rejectsGifFile` |
| nicht vorhandene Datei | nicht lesbar; Album unverändert | `FileInputSecurityTest.rejectsMissingFile` |
| PNG mit 50 MB + 1 Byte | zu groß; Album unverändert | `FileInputSecurityTest.rejectsSparsePngOverMaximumSize` |

Die Vorschläge `.jpg` mit PNG-Inhalt, 0 Byte, `../` und Steuerzeichen im Dateinamen sind in den Team-Unterlagen ausdrücklich noch nicht bestätigt. Dafür werden keine Erwartungen als beschlossen dokumentiert und keine Tests angelegt, bis eine Teamentscheidung vorliegt. Die existierenden Prüfungen zu Dateisignatur, Lesbarkeit und Dateigröße bleiben davon unberührt.

## 7. Performance (NFA-01)

Ziel: Ein Album mit 100 JPEG-Fotos nach A-10 (je etwa 4 MB) ist in jeder von fünf Messungen innerhalb von höchstens 3 Sekunden vollständig angezeigt (A-09/A-14). Zu messen ist vom Klick bis zum gezeichneten letzten Foto. Die App protokolliert dafür `A-14 start` und `A-14 end` mit Album-ID, Fotoanzahl und Dauer im Logger `de.dhbw.photoalbum.ui.timing`.

Referenzgerät: MacBook Pro 14" (2021, MacBookPro18,3), Apple M1 Pro (8 Kerne), 16 GB RAM, macOS 27.0.1. Jeder Durchlauf erfordert einen frisch gestarteten App-Prozess.

| Durchlauf | Dauer (ms) | ≤ 3000 ms? |
|---|---:|---|
| 1 | ausstehend | ausstehend |
| 2 | ausstehend | ausstehend |
| 3 | ausstehend | ausstehend |
| 4 | ausstehend | ausstehend |
| 5 | ausstehend | ausstehend |

**Ergebnis/Bewertung:** Noch nicht gemessen. Diese Arbeitsumgebung ist Windows; sie ersetzt das in A-14 festgelegte MacBook nicht. Das Ergebnis wird nach Ausführung auf dem Referenzgerät ergänzt. Zusätzliches Verhalten bei 1000 Fotos oder vielen Alben ist außerhalb der NFA und wird getrennt notiert.

## 8. Usability-Test (NFA-05)

Zielgruppe laut NFA-05: junge Erwachsene, die die App nicht kennen. Aufgaben ohne Anleitung:

1. Bei leerer Albenübersicht ein Album „Urlaub“ anlegen (NFA-Messaufgabe).
2. Das neu angelegte Album öffnen (Beobachtungsaufgabe).
3. Zur Albenübersicht zurückkehren (Beobachtungsaufgabe).

Für die Messaufgabe beginnt die Zeit mit Anzeige der Übersicht und endet, wenn das neue Album darin erscheint. Bestanden ist A-11 bei mindestens 4 von 5 Personen in weniger als 60 Sekunden. Beobachtende helfen nicht und notieren Verhalten statt Meinungen.

| Person | Zeit (s) | Album angelegt? | Beobachtung |
|---|---:|---|---|
| P1 | ausstehend | ausstehend | |
| P2 | ausstehend | ausstehend | |
| P3 | ausstehend | ausstehend | |
| P4 | ausstehend | ausstehend | |
| P5 | ausstehend | ausstehend | |

**Ergebnis:** Noch nicht durchgeführt; keine Testpersonen oder Beobachtungen werden vorweggenommen. Gefundene Probleme und zugehörige Issues sind nach dem Test zu ergänzen.

## 9. Evaluation Set für „Beschreibung vorschlagen“

Die Funktion ist nur entworfen und nicht implementiert. `eval/describe-photo/cases.yml` enthält zehn Referenzfälle mit Eingabe-Szenario, erwartetem Verhalten und Pass/Fail-Kriterien. Die Fälle stützen sich auf ARCHITECTURE.md Abschnitt 11 und KS-02/KS-03. Fälle mit zusätzlicher Datenschutz-/URL-Guardrail sind als Vorschläge gekennzeichnet; sie sind keine neue Produktanforderung, bis das Team sie beschließt. Die Szenarien spezifizieren synthetische Bild-Fixtures; deren Bilddateien sind vor einer tatsächlichen Evaluation noch bereitzustellen. Reale erkennbare Personen sind nicht erforderlich.

Die Suite ist ein späteres manuelles/modelbasiertes Evaluationsset, keine automatisierte Prüfung der nicht implementierten Funktion. Änderungen an Prompt oder Modell müssen mit denselben Fällen verglichen werden; Metadaten dürfen nicht an das Modell gehen und Ausgaben über `Photo.MAX_DESCRIPTION_LENGTH` dürfen keinen Vorschlag ergeben.

## 10. Coverage und Mutation

JaCoCo-Bericht und Klassen-/Branch-Coverage entstehen mit `.\mvnw.cmd verify`; HTML-Bericht: `target/site/jacoco/index.html`. Die drei Klassen mit der niedrigsten Branch-Coverage nach dem aktuellen vollständigen Lauf stehen unten. Bei gleicher Coverage sind weitere Klassen mit 0 % als Gleichstand genannt.

| Mutation in `Album.addPhoto` | Erwarteter fehlschlagender Test |
|---|---|
| `>=` wird zu `>` | `AlbumTest.rejectsHundredAndFirstPhoto` und `AddPhotoUseCaseTest.rejectsWhenAlbumIsFull` |
| Duplikatprüfung wird entfernt | `AlbumTest.rejectsDuplicateContent` und `AddPhotoUseCaseTest.rejectsDuplicateWithOtherFileName` |
| Kapazitäts- und Duplikatprüfung werden vertauscht | `AlbumTest.reportsDuplicateBeforeFullAlbum` und `AddPhotoUseCaseTest.reportsDuplicateBeforeFullAlbum` |

**Drei Klassen mit niedrigster Branch-Coverage** (JaCoCo-Lauf mit 160 Tests; Gleichstand bei 0 %):

1. `AlbumView` – 0/37 Branches (0 %)
2. `AlbumOverview` – 0/19 Branches (0 %)
3. `AlbumNameDialog` – 0/4 Branches (0 %; gleichauf mit `PhotoDescriptionDialog` und `FlashbackStyle`)
