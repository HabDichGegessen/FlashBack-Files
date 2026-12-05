# CHANGE_REQUEST.md · Photo Album

Impact Analysis zum Change Request CR-1 (Software Engineering II.1, Block 6). Dieser Teil (#82) nennt die betroffenen und neuen Anforderungen und Akzeptanzkriterien. Architektur, Datenmodell und ADRs stehen in Abschnitt 5 (#83), Tests, Risiken, Aufwand und Reihenfolge in Abschnitt 6 (#84). Alle IDs beziehen sich auf [REQUIREMENTS.md](REQUIREMENTS.md); dort ist noch nichts geändert.

## 1. Mini-Impact-Analysis (Folie 12)

### 1.1 Welche Anforderung widerspricht CR-1?

- **A-07** („eigene Kopie der Bilddatei je Album“) widerspricht CR-1.1 („Die Datei wird dabei nur einmal gespeichert.“).
- Daraus folgen Widersprüche zu CR-1.2: **AE-03** und **FA-09** löschen beim Löschen eines Albums die enthaltenen Fotos mit. Ein Foto, das auch in einem anderen Album liegt, darf dabei aber nicht verändert werden.

### 1.2 Welche Klasse ändert sich am stärksten?

- **`Album`** (Domäne). Heute besitzt es seine Fotos als Komposition (`List<Photo>`, „Album löschen löscht seine Fotos mit“). Künftig hält es nur noch Verweise auf Fotos (`PhotoId` und `ContentHash`, den Hash für die Duplikatregel je Album), weil ein Foto in mehreren Alben liegt (CR-1.1).
- Dadurch ändern sich `restore`, `photos()` und `removePhoto` (gibt einen Verweis zurück); `describePhoto` entfällt, Titel und Beschreibung ändert man am Foto. Einzelheiten in Abschnitt 5.

### 1.3 Welcher bestehende Test wird nach der Änderung rot?

- **`AlbumTest#tooLongTitleKeepsOldTitle`** („AK-05.3: Titel mit 101 Zeichen wird abgelehnt, alter Titel bleibt“): ruft `album.describePhoto(...)` auf. `describePhoto` entfällt (ADR-005), der Test kompiliert nicht mehr.
- **`AddPhotoUseCaseTest#allowsSamePhotoInOtherAlbum`** („AK-03.3: dasselbe Foto in einem anderen Album wird hinzugefügt“), Beispiel für geändertes Verhalten: Der Test erwartet nach dem Hinzufügen derselben Datei zu zwei Alben zwei Bildkopien; CR-1.1 verlangt, die Datei nur einmal zu speichern. Ob der Test angepasst wird, hängt von F-03 ab.

Vollständige Liste in Abschnitt 6.1.

## 2. Wortlaut CR-1

Quelle: Block 6, Folie 11 (wörtlich).

> **CHANGE REQUEST CR-1 · Auftraggeber · Priorität: hoch · Ziel: Release 1.1.0 zu Block 7**
>
> **CR-1.1** Ein Foto muss gleichzeitig in mehreren Alben enthalten sein können. Die Datei wird dabei nur einmal gespeichert. Titel und Beschreibung gehören zum Foto, nicht zum Album.
>
> **CR-1.2** Das Entfernen eines Fotos aus einem Album darf das Foto in anderen Alben nicht verändern. Ein Foto, das in keinem Album mehr liegt, muss nach Bestätigung endgültig gelöscht werden können.
>
> **CR-1.3** Die Nutzerin muss einem Foto bis zu 5 Tags (je 1–20 Zeichen, eindeutig je Foto, ohne Unterschied bei Groß-/Kleinschreibung) zuweisen und entfernen können.
>
> **CR-1.4** Die Nutzerin muss die Fotos eines Albums nach einem Tag filtern können; die Albumansicht zeigt die Anzahl der Treffer.
>
> **Unverändert:** max. 100 Fotos je Album (ein Foto zählt in jedem Album, in dem es liegt); Duplikatregel gilt je Album; alle bisherigen Akzeptanzkriterien bleiben gültig.

## 3. Betroffene Anforderungen

### 3.1 Übersicht

| ID | was ändert sich | Status | Quelle |
|---|---|---|---|
| 1.2 Systemgrenze | Schnittstelle „App ↔ eigene Ablage“ („eine eigene Kopie jeder Bilddatei je Album“) und Begründung „Eigene Kopie je Album“: Jede Bilddatei liegt nur einmal in der Ablage. Das Kontextdiagramm (`docs/design/kontextdiagramm.svg`, Beschriftung „Kopie je Album“) ist ebenfalls betroffen. | geändert | CR-1.1 |
| 2.1 Use-Case-Diagramm | neue Use Cases UC-08 bis UC-11 (3.2); das Diagramm (`docs/design/use-case-diagramm.svg`) und der Satz „UC-01 bis UC-07“ sind betroffen | geändert | CR-1.1 bis CR-1.4 |
| UC-04 Album löschen | Fotos, die auch in einem anderen Album liegen, bleiben dort erhalten; offen, siehe F-02 | geändert | CR-1.2 |
| UC-06 Foto entfernen | das Foto bleibt in anderen Alben unverändert; offen, siehe F-01 | geändert | CR-1.2 |
| AE-03 | „löscht die enthaltenen Fotos mit“ gilt nicht mehr für Fotos, die auch in einem anderen Album liegen; für Fotos nur in diesem Album offen, siehe F-02 | geändert | CR-1.2 |
| A-05 | „Dasselbe Foto darf in verschiedenen Alben liegen“ heißt künftig: ein gemeinsames Foto mit einer Datei, einem Titel und einer Beschreibung, nicht eine eigene Kopie je Album. Ob dieselbe Datei beim erneuten Hinzufügen zum vorhandenen Foto wird, ist offen, siehe F-03 | geändert | CR-1.1 |
| A-07 | Die eigene Kopie je Album entfällt; die Datei wird nur einmal gespeichert | entfällt | CR-1.1 |
| A-12 | Spalte „betrifft“ verweist auf A-07, das entfällt | geändert | CR-1.1 |
| FA-05 | Wortlaut bleibt; Titel und Beschreibung gelten künftig in allen Alben, in denen das Foto liegt (AK-05.7) | geändert | CR-1.1 |
| FA-09 | „zusammen mit den enthaltenen Fotos zu löschen“: Fotos, die auch in einem anderen Album liegen, bleiben dort unverändert; für Fotos nur in diesem Album offen, siehe F-02 | geändert | CR-1.2 |
| FA-10 | wird ergänzt: Andere Alben, in denen das Foto liegt, bleiben unverändert. Was mit einem Foto geschieht, das danach in keinem Album mehr liegt, ist offen, siehe F-01 | geändert | CR-1.2 |
| NFA-03 | Die Aufzählung der Grenzwerte wird um die Anzahl der Tags je Foto (5) und die Länge eines Tags (1–20 Zeichen) erweitert | geändert | CR-1.3 |
| NFA-04 | gilt zusätzlich für das endgültige Löschen eines Fotos (FA-12). Ob das Entfernen aus dem letzten Album Bilddaten löscht, ist offen, siehe F-01 | geändert | CR-1.2 |
| KS-01 | Die Aufzählung „Bilddaten, Metadaten, Titel oder Beschreibungen“ wird um Tags ergänzt, damit Tags wie Titel und Beschreibung erfasst sind | geändert | CR-1.3 |
| Abschnitt 8 Traceability | neue Zeilen für FA-11 bis FA-15 | geändert | CR-1.1 bis CR-1.4 |
| UC-08 bis UC-11 | neue Use Cases (3.2) | neu | CR-1.1 bis CR-1.4 |
| FA-11 bis FA-15 | neue funktionale Anforderungen (3.3) | neu | CR-1.1 bis CR-1.4 |
| AK-05.7, AK-09.5, AK-10.5, AK-11.x, AK-13.x, AK-14.x, AK-15.x | neue Akzeptanzkriterien (3.4) | neu | CR-1.1 bis CR-1.4 |

### 3.2 Neue Use Cases

| ID | Use Case | Ziel der Nutzer:in | FA | Quelle |
|---|---|---|---|---|
| UC-08 | Foto in weiteres Album aufnehmen | ein vorhandenes Foto zusätzlich in einem anderen Album wiederfinden | FA-11 | CR-1.1 |
| UC-09 | Foto endgültig löschen | ein Foto, das in keinem Album mehr liegt, vollständig loswerden | FA-12 | CR-1.2 |
| UC-10 | Fotos taggen | einem Foto Tags zuweisen und wieder entfernen | FA-13 · FA-14 | CR-1.3 |
| UC-11 | Fotos nach Tag filtern | in einem Album nur die Fotos mit einem Tag sehen | FA-15 | CR-1.4 |

### 3.3 Neue funktionale Anforderungen

Nach der SOPHIST-Satzschablone, nächste freie Nummer nach FA-10.

| ID | Anforderung | Verbindlichkeit | Kategorie | Herkunft | Stakeholder |
|---|---|---|---|---|---|
| FA-11 | Das System muss der Nutzer:in die Möglichkeit bieten, ein Foto, das bereits in einem Album liegt, zusätzlich in ein weiteres Album aufzunehmen, ohne die Bilddatei ein zweites Mal zu speichern. Für das weitere Album gelten FA-03 und FA-04. | muss | Use Case | UC-08 · CR-1.1 | S2 · S1 |
| FA-12 | Das System muss der Nutzer:in die Möglichkeit bieten, ein Foto, das in keinem Album mehr liegt, nach einer Bestätigungsabfrage endgültig zu löschen. | muss | Use Case | UC-09 · CR-1.2 | S2 · S1 · S4 |
| FA-13 | Das System muss der Nutzer:in die Möglichkeit bieten, einem Foto bis zu 5 Tags mit je 1–20 Zeichen zuzuweisen. Ein Tag darf je Foto nur einmal vorkommen; Groß- und Kleinschreibung werden dabei nicht unterschieden. Verstößt eine Zuweisung dagegen, muss das System sie ablehnen, den Grund anzeigen und das Foto unverändert lassen. | muss | Geschäftsregel | UC-10 · CR-1.3 | S2 · S1 |
| FA-14 | Das System muss der Nutzer:in die Möglichkeit bieten, einen Tag von einem Foto zu entfernen. | muss | Use Case | UC-10 · CR-1.3 | S2 · S1 |
| FA-15 | Das System muss der Nutzer:in die Möglichkeit bieten, die Fotos des geöffneten Albums nach einem Tag zu filtern; dabei muss das System die Anzahl der Fotos im geöffneten Album anzeigen, die den Tag tragen. | muss | Use Case | UC-11 · CR-1.4 | S2 · S1 |

### 3.4 Neue Akzeptanzkriterien

Format wie in REQUIREMENTS.md, Abschnitt 6. AK, die von einer offenen Frage abhängen, sind nur vermerkt.

**FA-05 · Titel und Beschreibung gehören zum Foto (CR-1.1)**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-05.7 | Normal | Foto X ohne Titel liegt in Album A und Album B | Nutzer:in gibt in Album A den Titel „Strand“ ein und speichert | Foto X hat auch in Album B den Titel „Strand“ |

**FA-09 · Album löschen (CR-1.2)**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-09.5 | Normal | Foto X mit Titel „Strand“ liegt in Album A und Album B | Nutzer:in wählt bei Album A „Löschen“ und bestätigt die Rückfrage | Album A ist gelöscht; Album B enthält Foto X weiter mit Titel „Strand“ |

Fotos, die nur in Album A liegen: offen, siehe F-02.

**FA-10 · Foto entfernen (CR-1.2)**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-10.5 | Normal | Foto X mit Titel „Strand“ liegt in Album A und Album B; Album A ist geöffnet | Nutzer:in entfernt Foto X und bestätigt die Rückfrage | Album A enthält Foto X nicht mehr; Album B enthält Foto X weiter mit Titel „Strand“ |

Foto liegt danach in keinem Album mehr: offen, siehe F-01.

**FA-11 · Foto in weiteres Album aufnehmen**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-11.1 | Normal | Foto X liegt in Album A; Album B hat 2 Fotos | Nutzer:in nimmt Foto X in Album B auf | Album B hat 3 Fotos, darunter Foto X; Album A ist unverändert; in der Ablage liegt die Bilddatei von Foto X genau einmal |
| AK-11.2 | Grenze | Foto X liegt in Album A; Album B hat 99 Fotos | Nutzer:in nimmt Foto X in Album B auf | Foto X wird aufgenommen; Album B hat 100 Fotos |
| AK-11.3 | Fehler | Foto X liegt in Album A; Album B hat 100 Fotos | Nutzer:in nimmt Foto X in Album B auf | abgelehnt; Hinweis, dass das Album voll ist; Album B hat weiter 100 Fotos |
| AK-11.4 | Fehler | Foto X liegt in Album A und Album B | Nutzer:in nimmt Foto X erneut in Album B auf | abgelehnt; Hinweis, dass das Foto schon im Album ist; Anzahl in Album B unverändert |
| AK-11.5 | Normal | Foto X mit Titel „Strand“ und Beschreibung „Sommer“ liegt in Album A | Nutzer:in nimmt Foto X in Album B auf | Foto X hat in Album B den Titel „Strand“ und die Beschreibung „Sommer“ |

Dieselbe Datei über „Foto hinzufügen“ in ein weiteres Album: offen, siehe F-03.

**FA-12 · Foto endgültig löschen**

AK-12.x: offen, siehe F-01 und F-04.

**FA-13 · Tags zuweisen**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-13.1 | Normal | Foto A ohne Tags | Nutzer:in weist den Tag „Strand“ zu | Foto A hat den Tag „Strand“ |
| AK-13.2 | Grenze | Foto A mit 4 Tags | Nutzer:in weist einen fünften, neuen Tag zu | Foto A hat 5 Tags |
| AK-13.3 | Fehler | Foto A mit 5 Tags | Nutzer:in weist einen sechsten, neuen Tag zu | abgelehnt; Hinweis, dass ein Foto höchstens 5 Tags haben darf; Foto A hat weiter 5 Tags |
| AK-13.4 | Grenze | Foto A ohne Tags | Nutzer:in weist einen Tag mit genau 1 Zeichen zu | Foto A hat diesen Tag |
| AK-13.5 | Grenze | Foto A ohne Tags | Nutzer:in weist einen Tag mit genau 20 Zeichen zu | Foto A hat diesen Tag |
| AK-13.6 | Fehler | Foto A ohne Tags | Nutzer:in weist einen Tag mit 21 Zeichen zu | abgelehnt; Hinweis, dass der Tag zu lang ist; Foto A hat weiter keine Tags |
| AK-13.7 | Fehler | Foto A ohne Tags | Nutzer:in weist einen leeren Tag (0 Zeichen) zu | abgelehnt; Hinweis, dass der Tag nicht leer sein darf; Foto A hat weiter keine Tags |
| AK-13.8 | Fehler | Foto A mit dem Tag „Strand“ | Nutzer:in weist den Tag „strand“ zu | abgelehnt; Hinweis, dass das Foto den Tag schon hat; Foto A hat weiter nur den Tag „Strand“ |
| AK-13.9 | Normal | Foto A mit dem Tag „Strand“; Foto B ohne Tags | Nutzer:in weist Foto B den Tag „Strand“ zu | Foto B hat den Tag „Strand“; Foto A ist unverändert |

Tag nur aus Leerzeichen: offen, siehe F-05. Emoji in Tags: offen, siehe F-06.

**FA-14 · Tag entfernen**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-14.1 | Normal | Foto A mit den Tags „Strand“ und „Sommer“ | Nutzer:in entfernt den Tag „Strand“ | Foto A hat nur noch den Tag „Sommer“ |
| AK-14.2 | Grenze | Foto A mit dem einzigen Tag „Strand“ | Nutzer:in entfernt den Tag „Strand“ | Foto A hat keine Tags |
| AK-14.3 | Grenze | Foto A mit 5 Tags | Nutzer:in entfernt einen Tag und weist danach einen neuen Tag zu | Foto A hat wieder 5 Tags, darunter den neuen |

Fehlerfall: CR-1.3 nennt keinen fachlichen Ablehnungsgrund; ein gescheitertes Speichern ist durch NFA-02 abgedeckt.

**FA-15 · Nach Tag filtern**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-15.1 | Normal | Album A mit 3 Fotos ist geöffnet; 2 davon haben den Tag „Strand“ | Nutzer:in filtert nach „Strand“ | die 2 Fotos mit dem Tag werden angezeigt; Anzahl der Treffer: 2 |
| AK-15.2 | Grenze | Album A mit 3 Fotos ist geöffnet; alle 3 haben den Tag „Strand“ | Nutzer:in filtert nach „Strand“ | alle 3 Fotos werden angezeigt; Anzahl der Treffer: 3 |
| AK-15.3 | Grenze | Album A mit 2 Fotos ist geöffnet, eines davon mit dem Tag „Strand“; Album B enthält ein weiteres Foto mit dem Tag „Strand“ | Nutzer:in filtert in Album A nach „Strand“ | nur das Foto aus Album A wird angezeigt; Anzahl der Treffer: 1 |

Filter mit anderer Groß-/Kleinschreibung: offen, siehe F-07. Kein Treffer und Filter aufheben: offen, siehe F-08.

### 3.5 Geprüft, laut CR-1 unverändert

- **AE-01, FA-04, AK-04.1–04.3:** bleiben; laut CR-1 zählt ein Foto in jedem Album, in dem es liegt.
- **FA-03, AK-03.1–03.4:** bleiben; laut CR-1 gilt die Duplikatregel je Album. Für AK-03.3 siehe F-03.
- **AK-05.1–05.6:** bleiben; FA-05 steht in 3.1, neu ist AK-05.7.
- **AK-09.1:** Der Wortlaut bleibt (CR-1: alle bisherigen AK bleiben gültig). „samt seinen 3 Fotos gelöscht“ passt aber nur, wenn die Fotos in keinem anderen Album liegen. Sonst gilt AK-09.5; siehe F-02.
- **AK-09.3, 09.4, 10.3, 10.4:** Der Wortlaut bleibt. Ob beim Löschen bzw. Entfernen überhaupt Bilddaten gelöscht werden, hängt von F-01 und F-02 ab.
- **FA-01, FA-02, AK-01.x, AK-02.x, A-13:** bleiben; das Hinzufügen einer Datei ändert sich nicht.
- **FA-06, FA-08, A-04, A-06:** bleiben; Albumnamen sind nicht betroffen.
- **FA-07, A-08, A-16, AK-07.x:** bleiben; das Filtern ist eine eigene Anforderung (FA-15).
- **NFA-01, A-09, A-10, A-14:** bleiben; die Messung gilt für ein Album mit 100 Fotos ohne Filter.
- **NFA-02:** bleibt; gilt auch für die neuen Aktionen (FA-11 bis FA-15).
- **NFA-05, A-11:** bleiben.
- **A-01, A-02, A-03, A-15, AE-02, AE-04, AE-05:** bleiben.
- **KS-02, KS-03, AK-KS-01.1:** bleiben.

## 4. Offene Fragen an den Auftraggeber

| ID | Frage | betrifft |
|---|---|---|
| F-01 | Ein Foto wird aus dem letzten Album entfernt, in dem es liegt. Wird es dann sofort (nach Rückfrage) endgültig gelöscht, oder bleibt es ohne Album bestehen, bis die Nutzer:in es endgültig löscht? Bleibt es bestehen, werden beim Entfernen keine Bilddaten mehr gelöscht. Dann ließen sich AK-10.3 und AK-10.4 nicht mehr wie formuliert prüfen, obwohl laut CR-1 alle bisherigen AK gültig bleiben. | FA-10 · FA-12 · NFA-04 · UC-06 · UC-09 · AK-10.3 · AK-10.4 · AK-12.x |
| F-02 | Ein Album wird gelöscht. Werden Fotos, die nur in diesem Album liegen, mitgelöscht (wie bisher AE-03), oder bleiben sie ohne Album bestehen? | AE-03 · FA-09 · NFA-04 · UC-04 · AK-09.1 · AK-09.3 · AK-09.4 |
| F-03 | Die Nutzer:in fügt über „Foto hinzufügen“ eine Datei zu Album B hinzu, die schon als Foto in Album A liegt (gleicher Inhalt, A-05). Entsteht dann ein neues Foto mit eigenem Titel und eigener Beschreibung, oder wird das vorhandene Foto in Album B aufgenommen? | A-05 · FA-03 · FA-11 · UC-05 · UC-08 · AK-03.3 |
| F-04 | Wo sieht die Nutzer:in Fotos, die in keinem Album liegen, um sie endgültig zu löschen? | FA-12 · UC-09 · AK-12.x |
| F-05 | Werden bei einem Tag Leerzeichen am Anfang und Ende entfernt, wie beim Albumnamen (A-04)? Gilt ein Tag nur aus Leerzeichen dann als leer? | FA-13 · NFA-03 · AK-13.x |
| F-06 | Zählt ein Emoji in einem Tag als ein Zeichen, wie beim Albumnamen (A-04) und bei Titel und Beschreibung (A-15)? | FA-13 · NFA-03 · AK-13.x |
| F-07 | Wird beim Filtern Groß- und Kleinschreibung unterschieden? Findet z. B. der Filter „strand“ ein Foto mit dem Tag „Strand“? | FA-15 · UC-11 · AK-15.x |
| F-08 | Gibt die Nutzer:in den Tag zum Filtern frei ein oder wählt sie ihn aus den vorhandenen Tags? Was zeigt die Albumansicht bei 0 Treffern, und wie wird der Filter wieder aufgehoben? | FA-15 · UC-11 · AK-15.x |

## 5. Architektur und Datenmodell

Grundlage: [ARCHITECTURE.md](ARCHITECTURE.md), [ADR-005](docs/adr/ADR-005-foto-eigenes-objekt.md) und der Code auf `main`. ARCHITECTURE.md, Diagramme und Code sind noch nicht geändert. Kernentscheidung (ADR-005): `Photo` wird ein eigenes Objekt mit eigener Speicherung, `Album` verweist nur noch auf seine Fotos, je Foto gibt es genau eine Bildkopie.

### 5.1 Betroffene Klassen und Ports

| Klasse | Schicht | was ändert sich | Quelle | hängt ab von |
|---|---|---|---|---|
| `Album` | Domäne | Komposition wird Verweis: hält `PhotoId` und `ContentHash` statt `Photo`; `restore`, `photos()`, `removePhoto` ändern sich, `describePhoto` entfällt (1.2). 100 Fotos und Duplikatregel bleiben hier | CR-1.1 · AE-01 · A-05 | – |
| `Photo` | Domäne | eigenes Objekt mit eigener Speicherung; `describe` wird öffentlich; neu: Tags hinzufügen und entfernen, Konstante für höchstens 5 Tags (NFA-03) | CR-1.1 · CR-1.3 · FA-13 · FA-14 | F-05, F-06 |
| `AlbumRepository` | Anwendung (Port) | Methoden bleiben; im gespeicherten Album stehen nur noch Verweise | CR-1.1 | – |
| `PhotoStorage` | Anwendung (Port) | Methoden bleiben; Bedeutung neu: eine Kopie je Foto statt je Album (Javadoc verweist auf A-07) | CR-1.1 · A-07 | – |
| `ImageInspector` | Anwendung (Port) | unverändert | – | – |
| `AddPhotoUseCase` | Anwendung | speichert zusätzlich das Foto über den neuen Port `PhotoRepository`; schreibt künftig Bildkopie, Fotodatei und Albumdatei (Reihenfolge für NFA-02 neu festzulegen) | CR-1.1 · NFA-02 | F-03: bei gleichem Inhalt vorhandenes Foto aufnehmen oder neues Foto anlegen |
| `RemovePhotoUseCase` | Anwendung | löscht die Kopie nicht mehr, solange das Foto noch in einem anderen Album liegt | CR-1.2 · FA-10 | F-01: Foto im letzten Album – mitlöschen oder ohne Album behalten |
| `DeleteAlbumUseCase` | Anwendung | prüft für jedes Foto, ob es noch in einem anderen Album liegt; nur dann bleibt es erhalten | CR-1.2 · FA-09 · AE-03 | F-02: Fotos nur in diesem Album – mitlöschen oder ohne Album behalten |
| `DescribePhotoUseCase` | Anwendung | lädt und speichert das Foto statt des Albums | CR-1.1 · FA-05 | – |
| `ShowAlbumUseCase` | Anwendung | lädt die Fotos eines Albums über die Verweise; eventuell Filter nach Tag | FA-07 · FA-15 | F-07, F-08 |
| `CleanUpCopiesUseCase` | Anwendung | behält die Kopien aller gespeicherten Fotos statt der Fotos aller Alben; ob Fotos ohne Album entfernt werden, ist offen | NFA-04 · ADR-005 | F-01, F-02 |
| `Reason`, `ErrorTranslator` | Anwendung | neue Gründe und Exceptions für Tags (zu viele, zu lang, leer, schon vorhanden) | FA-13 | F-05, F-06 |
| `AlbumJson`, `FileAlbumRepository` | Infrastruktur | Format Version 2 und Migration (5.3). Eine Albumdatei mit unbekannter `formatVersion` darf nicht als defekt übersprungen werden: `findAll` überspringt heute defekte Dateien, der Abgleich beim Start hielte deren Kopien dann für übrig und löschte sie | CR-1.1 · NFA-04 | – |
| `FilePhotoStorage` | Infrastruktur | nur Javadoc („jede Kopie gehört zu genau einem Foto in genau einem Album“) | CR-1.1 | – |
| `PhotoAlbumApp`, `AlbumView`, `PhotoDescriptionDialog` | Oberfläche | Tags zuweisen und entfernen, nach Tag filtern, Foto in weiteres Album aufnehmen, Foto endgültig löschen | FA-11 bis FA-15 | F-04, F-08 |
| `Main` | Composition Root | ruft beim Start einmal die Migration (5.3) und danach `CleanUpCopiesUseCase` auf. Hinweis: Im Code verdrahtet zurzeit noch `PhotoAlbumApp` (in `ui`) alle Objekte, und `CleanUpCopiesUseCase` wird beim Start nicht aufgerufen; das Verschieben nach `Main` ist #55. Die Migration braucht dieselbe Stelle | ADR-001 · ADR-005 | – |

### 5.2 Neue Klassen

Die Namen sind ein Vorschlag.

| Klasse | Schicht | Aufgabe | Quelle | hängt ab von |
|---|---|---|---|---|
| `Tag` | Domäne | Wertobjekt: 1–20 Zeichen, Konstante `MAX_LENGTH`; Vergleich ohne Unterschied bei Groß-/Kleinschreibung | CR-1.3 · FA-13 · NFA-03 | F-05, F-06 |
| `PhotoRepository` | Anwendung (Port) | Fotos speichern, finden, löschen | ADR-005 | – |
| `FilePhotoRepository`, `PhotoJson` | Infrastruktur | eine JSON-Datei je Foto (5.3) | ADR-005 | – |
| `InMemoryPhotoRepository` | Test | Ersatz für den Port in Tests (wie `InMemoryAlbumRepository`, ADR-001) | ADR-001 | – |
| `AddPhotoToAlbumUseCase` | Anwendung | UC-08 Foto in weiteres Album aufnehmen | FA-11 | – |
| `DeletePhotoPermanentlyUseCase` | Anwendung | UC-09 Foto endgültig löschen: Fotodatei und Bildkopie | FA-12 | F-01, F-04 |
| `AssignTagUseCase`, `RemoveTagUseCase` | Anwendung | UC-10 Tags zuweisen und entfernen | FA-13 · FA-14 | F-05, F-06 |
| Filtern nach Tag | Anwendung | UC-11; eigener Use Case oder Methode in `ShowAlbumUseCase` | FA-15 | F-07, F-08 |

### 5.3 Datenmodell

**Heute (Version 1, ARCHITECTURE.md Abschnitt 2):** Jede Albumdatei enthält ihre Fotos vollständig, mit Titel und Beschreibung; es gibt kein Versionsfeld.

**Neu (Version 2, ADR-005):**

```
<Datenordner>/albums/<albumId>.json       formatVersion 2: id, name, photos [{id, hash}]
<Datenordner>/photo-data/<photoId>.json   id, hash, format, sizeBytes, title, description, tags
<Datenordner>/photos/<photoId>.<jpg|png>  Bildkopie, unverändert
```

```json
{
  "formatVersion": 2,
  "id": "2474739f-1a9c-4e32-8920-f4f99af51581",
  "name": "Urlaub 2026",
  "photos": [
    {
      "id": "b14b9c78-370c-4a20-ac08-79758adec5d0",
      "hash": "64c2963a90dc59d44120df2225352276d6ba90db99bbbfe0403cc98709013da6"
    }
  ]
}
```

| Punkt | Festlegung |
|---|---|
| `formatVersion` | neues Feld in `album.json`; eine Albumdatei ohne das Feld ist Version 1 |
| Fotodaten | eine JSON-Datei je Foto unter `photo-data/` (Ordnername ist ein Vorschlag); nicht unter `photos/`, weil `deleteCopiesExcept` dort jede Datei löscht, die nicht `<photoId>.<jpg\|png>` heißt |
| Bildkopien | unverändert, eine je Foto, benannt nach der `PhotoId` |
| Migration | einmal beim Start, vor dem Abgleich: aus jedem eingebetteten Foto wird eine Fotodatei mit derselben `PhotoId`, danach wird die Albumdatei als Version 2 geschrieben; beides über eine temporäre Datei (NFA-02). Die Bildkopien bleiben, wo sie sind. Eine unterbrochene Migration läuft beim nächsten Start erneut mit demselben Ergebnis |
| gleicher Inhalt in mehreren Alben | wird bei der Migration nicht zusammengelegt, weil die Fotos verschiedene Titel haben können; siehe F-03 |
| unbekannte `formatVersion` | die Datei wird nicht übersprungen; der Abgleich beim Start löscht dann nichts |

### 5.4 ADRs

| ADR | Ergebnis |
|---|---|
| [ADR-001](docs/adr/ADR-001-repository.md) Speicher hinter Interfaces | gültig; der neue Port `PhotoRepository` folgt demselben Prinzip |
| [ADR-002](docs/adr/ADR-002-kopie-je-album.md) Kopie je Album | **ungültig**, Status „ersetzt durch ADR-005“; CR-1.1 verlangt, die Datei nur einmal zu speichern. Betrifft auch `CleanUpCopiesUseCase` |
| [ADR-003](docs/adr/ADR-003-fehlerbehandlung.md) Fehlerbehandlung | gültig; `Result.warning` weiter für nicht gelöschte Kopien, ob es beim Entfernen noch vorkommt, hängt von F-01 ab |
| [ADR-004](docs/adr/ADR-004-build-werkzeug.md) Build | gültig, nicht betroffen |
| [ADR-005](docs/adr/ADR-005-foto-eigenes-objekt.md) Foto als eigenes Objekt | neu; verworfen u. a.: Foto weiter in `album.json` einbetten und in allen Alben nachziehen |

### 5.5 Betroffene Dokumente

Nur aufgeführt, noch nicht geändert.

| Dokument | was ist betroffen |
|---|---|
| ARCHITECTURE.md, Abschnitt 1 | Komponentenübersicht: Anzahl Use Cases und Ports, Domäne um `Tag`, Entwurfsziel NFA-04 („eigene Kopie je Album“) |
| ARCHITECTURE.md, Abschnitt 2 | Ports und Adapter (`PhotoRepository`, `PhotoStorage` ohne A-07), Datenablage und JSON-Beispiel, Begründung der Bildkopien (ADR-002, A-07) |
| ARCHITECTURE.md, Abschnitt 3 | Regel „Album löschen löscht seine Fotos mit“ (AE-03, Komposition); neue Tag-Regeln |
| ARCHITECTURE.md, Abschnitt 5 | Klassendiagramm-Tabelle: `Album 1 ◆— 0..100 Photo`, `Album.describePhoto`, `PhotoStorage` (A-07) |
| ARCHITECTURE.md, Abschnitte 6.1 und 6.2 | Reihenfolge beim Hinzufügen (drei Dateien), Ablauf „Album löschen“ (F-02) |
| ARCHITECTURE.md, Abschnitte 8, 9, 10 | ADR-Tabelle, Konsistenzprüfung zu ADR-002, Schwäche „jedes Foto liegt mindestens doppelt“ |
| `docs/design/klassendiagramm.svg`, `crc-karten.svg`, `komponentenuebersicht.svg` | `Album`, `Photo`, neue Klassen und Port |
| `docs/design/sequenz-foto-hinzufuegen.svg`, `sequenz-album-loeschen.svg` | Abläufe wie in ARCHITECTURE.md 6.1 und 6.2 |
| AGENTS.md | Abgleich beim Start (ADR-002), Konstante für Tags |

### 5.6 Abhängig von offenen Fragen

| F-ID | betroffene Klassen | je nach Antwort |
|---|---|---|
| F-01 | `RemovePhotoUseCase`, `DeletePhotoPermanentlyUseCase`, `CleanUpCopiesUseCase` | Foto wird mitgelöscht: `RemovePhotoUseCase` löscht Fotodatei und Kopie, sobald es in keinem Album mehr liegt. Foto bleibt: `RemovePhotoUseCase` löscht keine Bilddaten mehr, gelöscht wird nur über `DeletePhotoPermanentlyUseCase` |
| F-02 | `DeleteAlbumUseCase`, `CleanUpCopiesUseCase` | Fotos nur in diesem Album werden mitgelöscht (wie bisher AE-03) oder bleiben ohne Album bestehen |
| F-03 | `AddPhotoUseCase`, `Album`, `PhotoRepository` | gleicher Inhalt in anderem Album: vorhandenes Foto aufnehmen (Suche nach Hash im `PhotoRepository` nötig) oder neues Foto mit eigener Kopie |
| F-04 | `PhotoAlbumApp`, `AlbumView`, eventuell neue Ansicht, `DeletePhotoPermanentlyUseCase` | wo Fotos ohne Album angezeigt werden |
| F-05, F-06 | `Tag` | Trim und Zählweise der Zeichen |
| F-07, F-08 | `Tag`, `ShowAlbumUseCase` bzw. Filter-Use-Case, `AlbumView` | Vergleich beim Filtern, Eingabe, Anzeige bei 0 Treffern, Filter aufheben |

## 6. Tests, Risiken, Aufwand und Reihenfolge

Grundlage: alle Tests in `src/test` auf `main`, Abschnitt 5 und [ADR-005](docs/adr/ADR-005-foto-eigenes-objekt.md). Tests, Code und Karten sind noch nicht geändert.

### 6.1 Tests, die rot werden

Gründe: **K** – kompiliert nicht mehr (Signatur ändert sich nach 5.1); **V** – die Prüfung widerspricht CR-1 bzw. ADR-005; **F** – ob der Test rot wird, hängt von der Antwort auf eine offene Frage ab (Abschnitt 4); **P** – hängt von einer offenen Entwurfsfrage ab (6.7).

Kompiliert eine einzige Testdatei nicht, ist `./mvnw verify` für alle Tests rot. Die Anpassungen der Kategorie K müssen deshalb im selben PR wie die Codeänderung liegen.

| Klasse#Methode (AK) | Grund | anpassen oder ersetzen |
|---|---|---|
| `AlbumTest#tooLongTitleKeepsOldTitle` (AK-05.3) | K: `Album.describePhoto` entfällt | ersetzen durch einen Test in `PhotoTest` (Titel mit 101 Zeichen ohne Emoji; bisher nur mit Emojis in `PhotoTest#rejectsTitleWithTooManyEmojis`) |
| `AlbumTest#removesPhoto` (AK-10.1) | K: `removePhoto` gibt einen Verweis statt `Photo` zurück | anpassen |
| `AddPhotoUseCaseTest`, alle 16 Tests | K: Konstruktor bekommt den Port `PhotoRepository` (5.1) | `setUp` anpassen |
| `AddPhotoUseCaseTest#allowsSamePhotoInOtherAlbum` (AK-03.3) | V/F: erwartet zwei Bildkopien, CR-1.1 verlangt die Datei nur einmal; F-03 | erst nach Antwort auf F-03 |
| `AddPhotoUseCaseTest#saveFailureLeavesNoTrace` (AK-NFA-02.1) | V: Hinzufügen schreibt Bildkopie, Fotodatei und Albumdatei | anpassen; neue Fehlerfälle in 6.2 |
| `DescribePhotoUseCaseTest`, alle 12 Tests | K: Konstruktor (`PhotoRepository`); Helfer `givenPhotoA` und `saved` laufen über `Album.restore` und `album.photos()` | anpassen; P-03 |
| `DescribePhotoUseCaseTest#unknownAlbum` | P: ob die `albumId` Parameter bleibt | P-03 |
| `ShowAlbumUseCaseTest`, alle 10 Tests | K: Konstruktor; die Fotos werden über die Verweise geladen (5.1), `PhotoStorage.readCopy(Photo)` braucht das Format | anpassen |
| `CleanUpCopiesUseCaseTest`, alle 5 Tests | K: Konstruktor; behält die Kopien aller gespeicherten Fotos (ADR-005); Helfer `saveAlbumWith` über `Album.restore` | anpassen |
| `CleanUpCopiesUseCaseTest#removesCopyOfDeletedAlbum` (AK-09.4) | F-02 | erst nach Antwort |
| `CleanUpCopiesUseCaseTest#removesCopyOfRemovedPhoto` (AK-10.4) | F-01 | erst nach Antwort |
| `RemovePhotoUseCaseTest`, alle 8 Tests | K: Helfer `saveAlbum` über `Album.restore`; `PhotoStorage.deleteCopy(Photo)` braucht das Foto aus `PhotoRepository` | anpassen |
| `RemovePhotoUseCaseTest#removesPhotoAndItsCopy` (AK-10.1), `#warnsWhenCopyCannotBeDeleted` (AK-10.3), `#leftoverCopyIsRemovedOnNextStart` (AK-10.4) | F-01: Foto B liegt nur in Album A; ob seine Kopie gelöscht wird, ist offen | erst nach Antwort |
| `DeleteAlbumUseCaseTest`, alle 7 Tests | K: wie `RemovePhotoUseCaseTest` | anpassen |
| `DeleteAlbumUseCaseTest#deletesAlbumWithItsCopies` (AK-09.1), `#warnsWhenOneCopyCannotBeDeleted` (AK-09.3), `#leftoverCopyIsRemovedOnNextStart` (AK-09.4) | F-02: die Fotos liegen nur in Album A | erst nach Antwort |
| `RenameAlbumUseCaseTest`, alle 11 Tests | K: nur der Helfer `saveAlbum` (`Album.restore` mit Fotos) | Helfer anpassen, Prüfungen bleiben |
| `FileAlbumRepositoryTest`, alle 13 Tests | K: Helfer `photo` und `album` über `Photo.restore` und `Album.restore` | Helfer anpassen |
| `FileAlbumRepositoryTest#savedAlbumSurvivesRestart` | V: `assertSameAlbum` vergleicht Format, Größe, Titel und Beschreibung im Album | anpassen (nur `id` und `hash`); der Rest in `FilePhotoRepositoryTest` |
| `FileAlbumRepositoryTest#writesDocumentedFields` | V: erwartet `format`, `sizeBytes`, `title`, `description` in der Albumdatei | ersetzen durch die Felder von Version 2 (5.3) |
| `FileAlbumRepositoryTest#saveOverwritesPreviousState` | P: `album.addPhoto(Photo)` | P-01 |
| `PhotoTest#rejectsTitleWithTooManyEmojis`, `#rejectsDescriptionWithTooManyEmojis`, `#acceptsEmptyTitleAndDescription` | P: `Photo.restore` | P-02 |
| `AlbumTest#addsPhotoAtTheEnd`, `#rejectsDuplicateContent`, `#allowsSameContentInOtherAlbum`, `#acceptsHundredthPhoto`, `#rejectsHundredAndFirstPhoto`, `#reportsDuplicateBeforeFullAlbum` | P: `album.addPhoto(Photo)` | P-01 |
| Testhelfer `InMemoryAlbumRepository.copy` | K: `Photo.restore` für jedes `album.photos()` | anpassen |
| Testhelfer `TestPhotos.albumWith` (in allen `AlbumTest`-Tests und in `AddPhotoUseCaseTest`) | P: `album.addPhoto(Photo)` | P-01 |

Bleiben grün: `AlbumNameTest`, `CreateAlbumUseCaseTest`, `FileImageInspectorTest`, `DomainIndependenceTest`, `FilePhotoStorageTest`. In `FilePhotoStorageTest#storesCopyUnderPhotoId` nennt der `@DisplayName` „A-07“, das entfällt; den Namen anpassen, die Prüfung bleibt. Testhelfer `FakePhotoStorage` und `FakeImageInspector` bleiben unverändert, weil `PhotoStorage` und `ImageInspector` ihre Methoden behalten.

Angepasste Tests behalten ihre AK-ID; keine Prüfung wird gelöscht oder abgeschwächt (AGENTS.md). Jede Anpassung wird im PR begründet (#86).

### 6.2 Neue Tests

Testname oder `@DisplayName` nennt die AK-ID (ISSUES_ABWEICHUNGEN.md, Block 5). Die Klassennamen folgen den Vorschlägen aus 5.2.

**Je neuer bzw. geänderter AK (3.4)**

| AK | Testklasse | geprüft wird |
|---|---|---|
| AK-05.7 | `DescribePhotoUseCaseTest` | Titel in Album A geändert, in Album B sichtbar |
| AK-09.5 | `DeleteAlbumUseCaseTest` | Album A gelöscht, Foto in Album B mit Titel bleibt, Bildkopie bleibt |
| AK-10.5 | `RemovePhotoUseCaseTest` | Foto aus Album A entfernt, in Album B unverändert, Bildkopie bleibt |
| AK-11.1 | `AddPhotoToAlbumUseCaseTest` | Album B hat 3 Fotos, Album A unverändert, genau eine Bildkopie |
| AK-11.2, AK-11.3 | `AddPhotoToAlbumUseCaseTest`, `AlbumTest` | 100. Foto angenommen, 101. abgelehnt (`Album.MAX_PHOTOS`) |
| AK-11.4 | `AddPhotoToAlbumUseCaseTest`, `AlbumTest` | Foto schon im Album: abgelehnt, Anzahl unverändert |
| AK-11.5 | `AddPhotoToAlbumUseCaseTest` | Titel und Beschreibung in Album B dieselben |
| AK-13.1 bis AK-13.9 | `TagTest` (Länge, leer), `PhotoTest` (Anzahl, Duplikat ohne Groß-/Kleinschreibung), `AssignTagUseCaseTest` (Ablauf, Meldung aus `Result`, Foto unverändert bei Fehler) | Normal-, Grenz- und Fehlerfälle wie in 3.4 |
| AK-14.1 bis AK-14.3 | `PhotoTest`, `RemoveTagUseCaseTest` | Tag entfernt, letzter Tag entfernt, wieder 5 Tags nach Entfernen und Zuweisen |
| AK-15.1 bis AK-15.3 | Test zum Filtern nach Tag (`ShowAlbumUseCaseTest` oder eigener Use Case, 5.2) | Treffer und Anzahl nur im geöffneten Album |

**Je neuer Klasse und Festlegung (5.2, 5.3)**

| Test | geprüft wird | Quelle |
|---|---|---|
| `TagTest` | 1 bzw. 20 Zeichen erlaubt, 0 und 21 abgelehnt; Konstante `Tag.MAX_LENGTH`; Vergleich ohne Groß-/Kleinschreibung | FA-13, NFA-03 |
| `PhotoTest` | Konstante für höchstens 5 Tags; Titel mit 101 Zeichen (ersetzt `AlbumTest#tooLongTitleKeepsOldTitle`) | NFA-03, AK-05.3 |
| `FilePhotoRepositoryTest` | eine Datei je Foto unter `photo-data/<photoId>.json`; Neustart; Speichern über eine temporäre Datei, bei Fehler alter Stand; nichts unter `photos/` | ADR-005, NFA-02 |
| `AddPhotoUseCaseTest` | Speichern der Fotodatei scheitert: Album unverändert, keine Bildkopie übrig | NFA-02 |
| `CleanUpCopiesUseCaseTest` | behält die Kopien aller gespeicherten Fotos, auch wenn ein Foto in mehreren Alben liegt | ADR-005, NFA-04 |
| Test der Migration | Version 1 wird Version 2 mit derselben `PhotoId`; unterbrochene Migration ergibt beim nächsten Lauf dasselbe; unbekannte `formatVersion` wird nicht übersprungen, Abgleich löscht dann nichts; Bildkopien bleiben | ADR-005, 5.3 |
| Integrationstest mit alter Beispieldatei | Albumdatei Version 1 und Bildkopien; nach Migration und Abgleich sind alle Fotos mit Titel und Beschreibung lesbar, keine Kopie gelöscht | #87, NFA-04 |

**Abhängig von offenen Fragen, nur vermerkt**

| Bereich | F-ID |
|---|---|
| AK-12.x Foto endgültig löschen (`DeletePhotoPermanentlyUseCaseTest`) | F-01, F-04 |
| Foto aus dem letzten Album entfernen; AK-10.1, 10.3, 10.4 für ein Foto nur in diesem Album | F-01 |
| Album löschen mit Fotos nur in diesem Album; AK-09.1, 09.3, 09.4 | F-02 |
| dieselbe Datei über „Foto hinzufügen“ in weiteres Album; AK-03.3 | F-03 |
| Tag nur aus Leerzeichen | F-05 |
| Emoji in Tags | F-06 |
| Filter mit anderer Groß-/Kleinschreibung | F-07 |
| Eingabe des Filters, 0 Treffer, Filter aufheben | F-08 |

### 6.3 Risiken

Gegenmaßnahmen, die nicht in ADR-005 stehen, sind Vorschläge und im Team abzustimmen.

| Nr. | Risiko | Gegenmaßnahme | Bezug |
|---|---|---|---|
| R-01 | Migration und Abgleich beim Start löschen Kopien: läuft der Abgleich vor oder ohne vollständige Migration, hält er Kopien migrierter Fotos für übrig | Reihenfolge nach ADR-005 (Migration vor dem Abgleich); Vorschlag: Abgleich nur, wenn die Migration fehlerfrei war; Integrationstest mit alter Beispieldatei (6.2) | ADR-005, NFA-04 |
| R-02 | Eine defekte Albumdatei wird von `findAll` übersprungen (`FileAlbumRepositoryTest#findAllSkipsBrokenFile`), der Abgleich löscht dann deren Kopien. Besteht schon heute; ADR-005 regelt nur die unbekannte `formatVersion`. Gilt künftig auch für defekte Fotodateien | im Team klären, ob der Abgleich bei einer defekten Datei nichts löscht; Test dazu | NFA-04, 5.1 |
| R-03 | NFA-02 bei drei Dateien: Absturz zwischen Bildkopie, Fotodatei und Albumdatei hinterlässt Reste oder ein Album verweist auf ein fehlendes Foto | Reihenfolge in ARCHITECTURE.md 6.1 festlegen (ADR-005); bei Fehler zurücklöschen wie bisher (ADR-003); Fehlerfall je Datei testen | NFA-02, ADR-003 |
| R-04 | Offene Fragen F-01 bis F-08 werden im Code entschieden | abhängige Teile erst nach der Antwort umsetzen; im PR vermerken | AGENTS.md, Abschnitt 4 |
| R-05 | `Album` zu ändern bricht die Kompilierung fast aller Tests (6.1); #86 überschreitet 400 Zeilen | #86 in zwei Teile aufteilen (6.6) | #86 |
| R-06 | CR-1: alle bisherigen AK bleiben gültig; Tests werden beim Anpassen abgeschwächt | AK-ID behalten, keine Prüfung löschen; Anpassung im PR begründen; Review liest die Tests | AGENTS.md, CR-1 |
| R-07 | Die Migration braucht `Main` als Composition Root; im Code verdrahtet noch `PhotoAlbumApp` alle Objekte, `CleanUpCopiesUseCase` wird beim Start nicht aufgerufen | #55 vor #87 erledigen | ADR-001, 5.1 |
| R-08 | Zwischenstand auf `main`: nach #86 kompiliert `AlbumJson` nicht ohne Anpassung, vor #87 gibt es kein Format Version 2 | in #86 `AlbumJson` nur so weit anpassen, dass es kompiliert, oder #86 und #87 direkt nacheinander mergen; kein Release zwischen #86 und #87 | #86, #87 |
| R-09 | NFA-01: ein Album öffnen liest bis zu 100 Fotodateien statt einer Albumdatei | Messung nach A-14 wiederholen (#73) | NFA-01, A-14 |
| R-10 | Ziel Release 1.1.0 zu Block 7; Antworten des Auftraggebers kommen spät | Teile ohne offene Frage zuerst (6.5) | CR-1 |

### 6.4 Aufwand

| Teil | Inhalt | Stunden |
|---|---|---|
| #86 a | `Tag`, Tags am `Photo`, Konstanten, `Reason` und `ErrorTranslator`, `AssignTagUseCase`, `RemoveTagUseCase`, Tests | 6 |
| #86 b | `Album` mit Verweisen, Port `PhotoRepository`, `InMemoryPhotoRepository`, Änderungen an sechs Use Cases, `AddPhotoToAlbumUseCase`, Filtern, rote Tests anpassen (6.1) | 14 |
| #87 | `FilePhotoRepository`, `PhotoJson`, `AlbumJson` Version 2, Migration, Aufruf in `Main`, Integrationstest, ARCHITECTURE.md Datenhaltung | 13 |
| #88 | Tags zuweisen und entfernen, Filter mit Trefferzahl, Foto in weiteres Album, Foto endgültig löschen, manuell durchklicken | 13 |
| Doku | übrige Dokumente aus 5.5 (ARCHITECTURE.md, Diagramme, AGENTS.md) | 6 |
| Puffer | Umsetzung der Antworten auf F-01 bis F-08 | 4 |
| **Summe** | | **56** |

Schätzung, im Team beim Review abzustimmen.

### 6.5 Reihenfolge der Umsetzung

1. **Offene Fragen F-01 bis F-08 an den Auftraggeber, #55 erledigen.** Begründung: Die Antworten blockieren nur die abhängigen Teile; #55 ist Voraussetzung für die Migration in `Main` (R-07).
2. **#86 a: `Tag` und Tags am `Photo`.** Begründung: hängt von keinem anderen Teil ab (außer F-05, F-06), keine roten Tests, erst Test, dann Code.
3. **#86 b: `Album` mit Verweisen, `PhotoRepository`, Use Cases.** Begründung: Grundlage für #87 und #88; die roten Tests aus 6.1 werden hier angepasst.
4. **#87: Dateiformat und Migration.** Begründung: hängt von #86 ab; ohne #87 gibt es kein Format Version 2, deshalb kein Release zwischen #86 und #87 (R-08).
5. **#88: Oberfläche**, parallel zu #87 nach #86. Begründung: braucht nur die Use Cases aus #86; die Teile zu F-04 und F-08 zuletzt.
6. **Doku aus 5.5 und Messung NFA-01 (#73).** Begründung: beschreibt den umgesetzten Stand; Messung erst mit fertigem Format.

### 6.6 Vorschläge zur Anpassung der Karten #86 bis #88

**#86 B6-08 Domäne und Use Cases**
- Liste der roten Tests aus 6.1 aufnehmen; jede Anpassung im PR begründen.
- Aufteilen in #86 a (`Tag`, Tags, Tag-Use-Cases) und #86 b (`Album` mit Verweisen, Use Cases), damit jeder PR unter 400 Zeilen bleibt (R-05).
- Ergänzen: Port `PhotoRepository` mit `InMemoryPhotoRepository`; neue Gründe in `Reason`; Konstanten nach NFA-03; `CleanUpCopiesUseCase` behält die Kopien aller gespeicherten Fotos (ADR-005).
- Ergänzen: `AlbumJson` nur so weit anpassen, dass der Build grün bleibt, oder mit #87 abstimmen (R-08).
- Teile, die von F-01 bis F-08 abhängen, ausnehmen; Entwurfsfragen P-01 bis P-03 vorher im Team klären.

**#87 B6-09 Dateiformat und Migration**
- **Abweichung zu ADR-005:** Die Karte sagt „Migration alter Dateien beim Laden“, ADR-005 sagt „Beim Start migriert die App einmal, bevor sie die Kopien abgleicht“. Vorschlag nach ADR-005: Migration einmal beim Start in `Main`, vor `CleanUpCopiesUseCase`; nicht beim Laden in `FileAlbumRepository`. Im Team bestätigen und die Karte anpassen.
- Ergänzen: `FilePhotoRepository` und `PhotoJson` (Ordner `photo-data/`); unbekannte `formatVersion` wird nicht übersprungen; Test für eine unterbrochene Migration; Integrationstest mit alter Beispieldatei und Bildkopien (6.2).
- Ergänzen: ARCHITECTURE.md Abschnitt 2 und Reihenfolge beim Hinzufügen in 6.1 (ADR-005).
- Ergänzen: hängt zusätzlich von #55 ab (R-07); Entwurfsfrage P-04.

**#88 B6-10 Oberfläche**
- Die vier Aktionen nennen: Tags zuweisen und entfernen, nach Tag filtern mit Trefferzahl, Foto in weiteres Album aufnehmen, Foto endgültig löschen.
- Ergänzen: Meldungen nur aus `Result` über `reason().message()`, drei Zweige ok / warning / error.
- Ergänzen: Protokoll für das manuelle Durchklicken mit den AK-IDs aus 3.4.
- Vermerken: „Foto endgültig löschen“ hängt von F-04 ab, der Filter von F-08.
- Ergänzen: Messung NFA-01 nach A-14 wiederholen (#73, R-09).

### 6.7 Offene Entwurfsfragen an das Team

Fragen an das Team, nicht an den Auftraggeber; weder in ARCHITECTURE.md noch in ADR-005 festgelegt.

| ID | Frage | betroffene Klassen | betroffene Tests |
|---|---|---|---|
| P-01 | Welche Signatur hat `Album.addPhoto`, wenn `Album` nur Verweise hält (weiter `Photo` oder `PhotoId` und `ContentHash`)? | `Album`, `AddPhotoUseCase`, `AddPhotoToAlbumUseCase` | `AlbumTest` (6 Tests, 6.1), `TestPhotos.albumWith`, `FileAlbumRepositoryTest#saveOverwritesPreviousState` |
| P-02 | Bekommt `Photo.restore` einen Parameter für Tags? | `Photo`, `PhotoJson`, `InMemoryPhotoRepository` | `PhotoTest` (3 Tests, 6.1), `InMemoryAlbumRepository.copy` |
| P-03 | Behält `DescribePhotoUseCase.execute` die `albumId`, obwohl Titel und Beschreibung am Foto geändert werden? | `DescribePhotoUseCase`, `PhotoDescriptionDialog` | `DescribePhotoUseCaseTest#unknownAlbum` und übrige Aufrufe |
| P-04 | Name und Schicht der Klasse für die Migration (in 5.2 nicht genannt) | `Main`, `FileAlbumRepository`, neue Klasse | Test der Migration, Integrationstest (6.2) |
