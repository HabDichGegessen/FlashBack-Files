# Refactoring: Laden und Speichern eines Albums in den Use Cases (#85)

Block 6, Karte B6-07. Ein Refactoring verbessert die innere Struktur, ohne das Verhalten zu ändern. Wir sind nach den fünf Schritten von Folie 10 vorgegangen:
1. Verhalten mit Tests festhalten.
2. Eine kleine Änderung machen.
3. Die Tests laufen lassen.
4. Den Diff prüfen.
5. Committen.

Die Refactoring-Commits enthalten keine fachliche Änderung.

## 1. Ausgangssituation

**Stelle:** Schicht `application`, Paket `application.usecase`. Stand `main` bei e0167d3.

**Smell:** doppelter Code (*Duplicated Code*). Wer ein Album ändert oder liest, schreibt dafür in jedem Use Case dieselben Zeilen. Diese Zeilen übersetzen Speicherfehler in einen `Reason` (ADR-003).

```java
Optional<Album> found;
try {
    found = albums.findById(albumId);
} catch (StorageException e) {
    return Result.error(Reason.LOAD_FAILED);
}
if (found.isEmpty()) {
    return Result.error(Reason.ALBUM_NOT_FOUND);
}
Album album = found.get();
// … Regel der Domäne aufrufen …
try {
    albums.save(album);
} catch (StorageException e) {
    return Result.error(Reason.SAVE_FAILED);
}
```

**Nachweis:** Wo die Blöcke stehen, haben wir im Code gezählt (`git grep -A1 'try {'` auf `albums.findById` und `albums.save`).

| Block | Zeilen je Vorkommen | Vorkommen |
|---|---|---|
| Album laden: `findById`, `LOAD_FAILED`, `ALBUM_NOT_FOUND` | 10 | 6: `AddPhotoUseCase.execute`, `DeleteAlbumUseCase.execute`, `DescribePhotoUseCase.execute`, `RemovePhotoUseCase.execute`, `ShowAlbumUseCase.readPhoto`, dazu `ShowAlbumUseCase.openAlbum` in anderer Form (`Optional.map`) |
| Album speichern: `save`, `SAVE_FAILED` | 5 | 5: `AddPhotoUseCase.persist`, `CreateAlbumUseCase.save`, `DescribePhotoUseCase.execute`, `RemovePhotoUseCase.execute`, `RenameAlbumUseCase.execute` |

**Metrik vorher** (Zeilen je Datei und je Methode, mit Kommentaren):

| Use Case | Zeilen | try-Blöcke um `findById`/`save` | längste Methode |
|---|---|---|---|
| `AddPhotoUseCase` | 88 | 2 | `execute` 28 |
| `CreateAlbumUseCase` | 49 | 1 | `execute` 14 |
| `DeleteAlbumUseCase` | 61 | 1 | `execute` 31 |
| `DescribePhotoUseCase` | 54 | 2 | `execute` 27 |
| `RemovePhotoUseCase` | 68 | 2 | `execute` 36 |
| `RenameAlbumUseCase` | 56 | 1 | `execute` 29 |
| `ShowAlbumUseCase` | 82 | 2 | `readPhoto` 22 |
| **Summe** | **458** | **11** | |

`CreateAlbumUseCase` und `RenameAlbumUseCase` lesen über `findAll`, weil sie die Namen aller Alben brauchen. Bei ihnen ist nur das Speichern doppelt.

**Testabdeckung vorher:** Gemessen mit JaCoCo aus `./mvnw clean verify` auf `main` (168 Tests). Im Paket `application.usecase` waren alle 32 Zweige abgedeckt, 5 von 238 Zeilen liefen nie:

| Stelle | Vom Umbau berührt? |
|---|---|
| `AddPhotoUseCase` Z. 57–58: `catch (UnreadableFileException)` | nein |
| `AddPhotoUseCase` Z. 84: Kopie lässt sich nach gescheitertem Speichern nicht löschen | ja, über `persist` |
| `ShowAlbumUseCase` Z. 66–67: `readPhoto` meldet `LOAD_FAILED` | ja |

Für jeden anderen Lade- oder Speicherfehler prüfte je Use Case ein Test den `Reason` (Tabelle in Abschnitt 5).

**Hinweis zur Messung:** Ohne `clean` liegen in `target/` noch Klassen und Berichte aus anderen Branches. Surefire führt diese Tests dann mit aus, und die Zahlen stimmen nicht. Alle Werte hier stammen deshalb aus `./mvnw clean verify`.

## 2. Problem

- **Eine Regel an elf Stellen.** Welcher Speicherfehler zu welchem `Reason` wird, gehört zu ADR-003. Diese Zuordnung steht elfmal im Code. Eine Änderung daran muss an allen Stellen gleich ankommen, sonst melden zwei Use Cases denselben Fehler verschieden. Der Ansatz ist derselbe wie bei NFA-03: eine Festlegung an genau einer Stelle.
- **Die eigentliche Aufgabe geht unter.** In `DescribePhotoUseCase.execute` gehören 15 der 27 Zeilen zum Laden und Speichern. Was der Use Case fachlich tut (`album.describePhoto`), steht in der Mitte.
- **Der Change Request vervielfacht den Block.** Zum Change Request CR-1 sieht die Impact Analysis (#84, PR #156, noch nicht gemergt) neue Use Cases vor: Tags zuweisen und entfernen sowie ein Foto in ein weiteres Album aufnehmen. Jeder davon lädt und speichert ein Album. Ohne Umbau würde jeder den Block noch einmal kopieren.

## 3. Ziel

Laden und Speichern eines Albums stehen an einer Stelle im Paket `application.usecase`. Die Use Cases rufen diese Stelle auf und enthalten danach nur noch ihre eigene Koordination. Folgendes ändert sich nicht:
- Welcher `Reason` in welchem Fall zurückkommt.
- In welcher Reihenfolge die Ports aufgerufen werden.
- Das Verhalten bei Fehlern (NFA-02, NFA-04).
- Die öffentliche Schnittstelle der Use Cases und `Main`.

## 4. Schritte

Jeder Schritt ist ein eigener Commit. Nach jedem Schritt lief `./mvnw clean verify` grün. Vor dem Commit haben wir jeweils den Diff gelesen (Folie 10, Schritt 4).

| # | Commit | Was | Tests |
|---|---|---|---|
| 0a | `test(application): pin LOAD_FAILED of readPhoto before refactor` | Verhalten festhalten: neuer Test `ShowAlbumUseCaseTest.readPhotoReportsLoadFailure` für die Lücke Z. 66–67 | 169 grün |
| 0b | `test(application): pin rollback when copy cannot be deleted` | Verhalten festhalten: neuer Test `AddPhotoUseCaseTest.saveFailureWithUndeletableCopy` für Z. 84. Dafür kann `FakePhotoStorage` mit `failOnAnyDelete()` jedes Löschen scheitern lassen, auch das einer Kopie, deren `PhotoId` erst im Use Case entsteht | 170 grün |
| 1 | `refactor(usecase): extract AlbumAccess, use it in DescribePhoto` | `AlbumAccess` mit `withAlbum` (laden) und `save` (speichern) anlegen und zuerst nur in `DescribePhotoUseCase` nutzen | 170 grün |
| 2 | `… in RemovePhoto` | Laden und Speichern; die Kopie wird weiter erst nach erfolgreichem Speichern gelöscht (AK-10.3) | 170 grün |
| 3 | `… in DeleteAlbum` | nur Laden; `albums.delete` bekommt weiter die übergebene `albumId` | 170 grün |
| 4 | `… in ShowAlbum` | `openAlbum` und `readPhoto` | 170 grün |
| 5 | `… in AddPhoto` | Laden und Speichern; das Zurücknehmen der Kopie bei `SAVE_FAILED` bleibt in `persist` | 170 grün |
| 6 | `… in CreateAlbum, RenameAlbum` | nur Speichern; beide lesen weiter über `findAll`, weil sie alle Namen brauchen | 170 grün |
| 7 | `refactor(usecase): drop unused Album import in DeleteAlbum` | nach Schritt 3 übrig gebliebener Import | 170 grün |

Beim Lesen der Diffs ist uns zweimal etwas aufgefallen:
- **Schritt 3:** Der erste Entwurf übergab `album.id()` statt der übergebenen `albumId` an `albums.delete`. Fachlich ist das dieselbe Id. Für ein reines Refactoring haben wir trotzdem vor dem Commit wieder `albumId` durchgereicht.
- **Schritt 7:** Der unbenutzte Import ist erst nach Schritt 3 aufgefallen. Er hat deshalb einen eigenen Commit.

**Entwurf von `AlbumAccess`:**
- **Sichtbarkeit:** nur im Paket sichtbar, mit statischen Methoden wie `ErrorTranslator`. `ui` sieht die Klasse nicht. `Main` und der Composition Root (ADR-001) bleiben unverändert, weil kein neues Objekt verdrahtet werden muss.
- **`withAlbum(albums, albumId, action)`:** Nur `findById` steht im `try`. Ein Fehler in `action` wird deshalb nicht fälschlich zu `LOAD_FAILED`, genau wie vorher.
- **`save(albums, album, value)`:** gibt `ok(value)` oder `error(SAVE_FAILED)` zurück. So passt die Methode für `Result<Void>` (`value = null`, wie bisher `Result.ok(null)`), `Result<AlbumId>` und `Result<PhotoId>`.

**Bewusst nicht geändert:**
- `LOAD_FAILED` nach `findAll` in `CreateAlbumUseCase`, `RenameAlbumUseCase` und `ShowAlbumUseCase.listAlbums`. Dort geht es um das Lesen aller Alben, nicht um ein Album.
- `DELETE_FAILED` in `DeleteAlbumUseCase`.
- Fehler beim Ablegen, Lesen und Löschen von Bildkopien.
- `CleanUpCopiesUseCase`.

## 5. Absicherung durch Tests

**Bestehende Tests:** Für den Umbau wurde kein bestehender Test geändert oder gelöscht. Die betroffenen Fälle prüfte schon vorher je Use Case ein Test:

| Use Case | `LOAD_FAILED` | `ALBUM_NOT_FOUND` | `SAVE_FAILED` |
|---|---|---|---|
| `AddPhotoUseCase` | `albumCannotBeRead` | `unknownAlbum` | `saveFailureLeavesNoTrace`, neu `saveFailureWithUndeletableCopy` |
| `CreateAlbumUseCase` | (über `findAll`, unverändert) | – | `reportsSaveFailure` |
| `DeleteAlbumUseCase` | `deletesNothingWhenAlbumCannotBeRead` | `unknownAlbumDeletesNothing` | – (speichert nicht) |
| `DescribePhotoUseCase` | `albumCannotBeRead` | `unknownAlbum` | `keepsOldValuesWhenSaveFails` |
| `RemovePhotoUseCase` | `changesNothingWhenAlbumCannotBeRead` | `unknownAlbumChangesNothing` | `keepsEverythingWhenSaveFails` |
| `RenameAlbumUseCase` | (über `findAll`, unverändert) | `unknownAlbum` | `reportsSaveFailure` |
| `ShowAlbumUseCase` | `openAlbumReportsLoadFailure`, neu `readPhotoReportsLoadFailure` | `openUnknownAlbum`, `readPhotoOfUnknownAlbum` | – |

**Mutation von Hand:** Nach dem Umbau steckt die Übersetzung nur noch in `AlbumAccess`. Wir haben dort je einen Fehler eingebaut und `./mvnw test -Dtest='*UseCaseTest'` laufen lassen (83 Tests). Danach haben wir den Code zurückgesetzt.

| Mutant in `AlbumAccess` | rote Tests |
|---|---|
| M1: `LOAD_FAILED` → `ALBUM_NOT_FOUND` | 6: `AddPhoto.albumCannotBeRead`, `DeleteAlbum.deletesNothingWhenAlbumCannotBeRead`, `DescribePhoto.albumCannotBeRead`, `RemovePhoto.changesNothingWhenAlbumCannotBeRead`, `ShowAlbum.openAlbumReportsLoadFailure`, `ShowAlbum.readPhotoReportsLoadFailure` |
| M2: `ALBUM_NOT_FOUND` → `LOAD_FAILED` | 6: die `unknownAlbum…`-Tests von AddPhoto, DeleteAlbum, DescribePhoto, RemovePhoto und `ShowAlbum.openUnknownAlbum`, `ShowAlbum.readPhotoOfUnknownAlbum` |
| M3: `error(SAVE_FAILED)` → `ok(value)` | 6: `AddPhoto.saveFailureLeavesNoTrace`, `AddPhoto.saveFailureWithUndeletableCopy`, `CreateAlbum.reportsSaveFailure`, `DescribePhoto.keepsOldValuesWhenSaveFails`, `RemovePhoto.keepsEverythingWhenSaveFails`, `RenameAlbum.reportsSaveFailure` |

Alle drei Mutanten werden erkannt. Bei M1 ist der neue Test `readPhotoReportsLoadFailure` dabei. Vor Schritt 0a hätte kein Test angeschlagen, wenn nur `readPhoto` beim Lesefehler einen falschen Grund gemeldet hätte.

## 6. Ergebnis

Gemessen auf dem Branch nach Schritt 7, mit denselben Zählregeln wie in Abschnitt 1:

| Use Case | Zeilen vorher → nachher | try-Blöcke um `findById`/`save` | längste Methode vorher → nachher |
|---|---|---|---|
| `AddPhotoUseCase` | 88 → 78 | 2 → 0 | `execute` 28 → `add` 17 |
| `CreateAlbumUseCase` | 49 → 40 | 1 → 0 | `execute` 14 → 14 |
| `DeleteAlbumUseCase` | 61 → 52 | 1 → 0 | `execute` 31 → `delete` 19 |
| `DescribePhotoUseCase` | 54 → 39 | 2 → 0 | `execute` 27 → `describe` 8 |
| `RemovePhotoUseCase` | 68 → 59 | 2 → 0 | `execute` 36 → `remove` 22 |
| `RenameAlbumUseCase` | 56 → 51 | 1 → 0 | `execute` 29 → 24 |
| `ShowAlbumUseCase` | 82 → 71 | 2 → 0 | `readPhoto` 22 → `listAlbums`/`readCopy` 11 |
| **Summe Use Cases** | **458 → 390** | **11 → 0** | |
| neu `AlbumAccess` | – → 48 | 2 (je einer für laden und speichern) | `withAlbum` 12 |

**Paket `application.usecase` laut JaCoCo:**

| Wert | vorher | nachher |
|---|---|---|
| Zeilen | 238 | 201 |
| davon nie ausgeführt | 5 | 2 |
| Zweige | 32, alle abgedeckt | 28, alle abgedeckt |
| Tests | 168 | 170 (+2 aus Schritt 0) |

- Die Zuordnung Speicherfehler → `Reason` steht an einer Stelle statt an elf.
- Die Use Cases zeigen ihre eigentliche Aufgabe am Anfang der Methode, zum Beispiel `DescribePhotoUseCase.describe` mit 8 Zeilen.
- Ein neuer Use Case aus dem Change Request lädt und speichert ein Album mit zwei Aufrufen.
- Insgesamt kommen mit `AlbumAccess` 438 statt 458 Zeilen heraus, also nur 20 weniger. Der Gewinn liegt in der einen Stelle für die Regel und nicht in der Zeilenzahl.

**Verhalten unverändert:**
- Die öffentlichen Signaturen sind gleich.
- Die Ports werden in derselben Reihenfolge aufgerufen.
- `Main` und `ui` sind nicht geändert.
- Alle 168 vorhandenen Tests laufen unverändert grün.

**Offen, nicht Teil dieses Refactorings:**
- `AddPhotoUseCase` Z. 57–58 (`catch (UnreadableFileException)`) führt weiterhin kein Test aus.
- Ob es für den neuen Port `PhotoRepository` (ADR-005, #86) eine ähnliche Stelle geben soll, entscheidet #86. Hier ist das nicht festgelegt.
