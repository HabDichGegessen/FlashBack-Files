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
- **`AddPhotoUseCaseTest#allowsSamePhotoInOtherAlbum`** („AK-03.3: dasselbe Foto in einem anderen Album wird hinzugefügt“), Beispiel für geändertes Verhalten: Der Test erwartet nach dem Hinzufügen derselben Datei zu zwei Alben zwei Bildkopien; CR-1.1 verlangt, die Datei nur einmal zu speichern. Nach A-18 wird das vorhandene Foto aufgenommen; der Test wird so angepasst, dass genau eine Bildkopie erwartet wird.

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
| 2.1 Use-Case-Diagramm | neue Use Cases UC-08, UC-10 und UC-11 (3.2); das Diagramm (`docs/design/use-case-diagramm.svg`) und der Satz „UC-01 bis UC-07“ sind betroffen | geändert | CR-1.1 bis CR-1.4 |
| UC-04 Album löschen | Fotos, die auch in einem anderen Album liegen, bleiben dort erhalten; Fotos, die danach in keinem Album mehr liegen, werden mitgelöscht (A-17) | geändert | CR-1.2 · A-17 |
| UC-06 Foto entfernen | das Foto bleibt in anderen Alben unverändert; liegt es danach in keinem Album mehr, wird es endgültig gelöscht (A-17) | geändert | CR-1.2 · A-17 |
| AE-03 | „löscht die enthaltenen Fotos mit“ gilt nur noch für Fotos, die danach in keinem Album mehr liegen (A-17); Fotos, die auch in einem anderen Album liegen, bleiben dort | geändert | CR-1.2 · A-17 |
| A-05 | „Dasselbe Foto darf in verschiedenen Alben liegen“ heißt künftig: ein gemeinsames Foto mit einer Datei, einem Titel und einer Beschreibung, nicht eine eigene Kopie je Album. Wird dieselbe Datei über „Foto hinzufügen“ in ein weiteres Album gelegt, wird das vorhandene Foto aufgenommen (A-18) | geändert | CR-1.1 · A-18 |
| A-07 | Die eigene Kopie je Album entfällt; die Datei wird nur einmal gespeichert | entfällt | CR-1.1 |
| A-12 | Spalte „betrifft“ verweist auf A-07, das entfällt | geändert | CR-1.1 |
| FA-05 | Wortlaut bleibt; Titel und Beschreibung gelten künftig in allen Alben, in denen das Foto liegt (AK-05.7) | geändert | CR-1.1 |
| FA-09 | neuer Wortlaut: „Das System muss der Nutzer:in die Möglichkeit bieten, ein Album nach einer Bestätigungsabfrage zu löschen. Fotos, die danach in keinem Album mehr liegen, muss das System dabei endgültig löschen; Fotos, die auch in einem anderen Album liegen, müssen dort unverändert bleiben.“ | geändert | CR-1.2 · A-17 |
| FA-10 | neuer Wortlaut: „Das System muss der Nutzer:in die Möglichkeit bieten, ein Foto nach einer Bestätigungsabfrage aus dem geöffneten Album zu entfernen. Liegt das Foto danach in keinem Album mehr, muss das System es endgültig löschen; andere Alben, in denen das Foto liegt, müssen unverändert bleiben.“ | geändert | CR-1.2 · A-17 |
| NFA-03 | Die Aufzählung der Grenzwerte wird um die Anzahl der Tags je Foto (5) und die Länge eines Tags (1–20 Zeichen) erweitert | geändert | CR-1.3 |
| NFA-04 | Wortlaut bleibt: Bilddaten, die nur zu dem gelöschten Album oder entfernten Foto gehören, werden gelöscht; das sind nach A-17 die Fotos, die danach in keinem Album mehr liegen. Bilddaten eines Fotos, das noch in einem anderen Album liegt, bleiben | geändert (Bedeutung) | CR-1.2 · A-17 |
| KS-01 | Die Aufzählung „Bilddaten, Metadaten, Titel oder Beschreibungen“ wird um Tags ergänzt, damit Tags wie Titel und Beschreibung erfasst sind | geändert | CR-1.3 |
| Abschnitt 8 Traceability | neue Zeilen für FA-11, FA-13 bis FA-15 | geändert | CR-1.1 bis CR-1.4 |
| A-17 bis A-22 | Teamentscheidungen zu CR-1 (Abschnitt 4) | neu | CR-1.2 bis CR-1.4 |
| UC-08, UC-10, UC-11 | neue Use Cases (3.2); UC-09 entfällt (A-17) | neu | CR-1.1 bis CR-1.4 |
| FA-11, FA-13 bis FA-15 | neue funktionale Anforderungen (3.3); FA-12 entfällt (A-17) | neu | CR-1.1 bis CR-1.4 |
| AK-03.5, AK-05.7, AK-09.5, AK-09.6, AK-10.5, AK-10.6, AK-11.x, AK-13.x, AK-14.x, AK-15.x | neue Akzeptanzkriterien (3.4) | neu | CR-1.1 bis CR-1.4 · A-17 bis A-21 |

### 3.2 Neue Use Cases

| ID | Use Case | Ziel der Nutzer:in | FA | Quelle |
|---|---|---|---|---|
| UC-08 | Foto in weiteres Album aufnehmen | ein vorhandenes Foto zusätzlich in einem anderen Album wiederfinden | FA-11 | CR-1.1 |
| UC-09 | ~~Foto endgültig löschen~~ – entfällt: Ein Foto, das in keinem Album mehr liegt, wird beim Entfernen bzw. Album-Löschen mit der bestehenden Rückfrage gelöscht (A-17, UC-04, UC-06) | – | – | CR-1.2 · A-17 |
| UC-10 | Fotos taggen | einem Foto Tags zuweisen und wieder entfernen | FA-13 · FA-14 | CR-1.3 |
| UC-11 | Fotos nach Tag filtern | in einem Album nur die Fotos mit einem Tag sehen | FA-15 | CR-1.4 |

### 3.3 Neue funktionale Anforderungen

Nach der SOPHIST-Satzschablone, nächste freie Nummer nach FA-10.

| ID | Anforderung | Verbindlichkeit | Kategorie | Herkunft | Stakeholder |
|---|---|---|---|---|---|
| FA-11 | Das System muss der Nutzer:in die Möglichkeit bieten, ein Foto, das bereits in einem Album liegt, zusätzlich in ein weiteres Album aufzunehmen, ohne die Bilddatei ein zweites Mal zu speichern. Für das weitere Album gelten FA-03 und FA-04. | muss | Use Case | UC-08 · CR-1.1 | S2 · S1 |
| FA-12 | entfällt; geht nach A-17 in FA-09 und FA-10 auf (neuer Wortlaut in 3.1). Die Nummer wird nicht neu vergeben. | – | – | CR-1.2 · A-17 | – |
| FA-13 | Das System muss der Nutzer:in die Möglichkeit bieten, einem Foto bis zu 5 Tags mit je 1–20 Zeichen zuzuweisen. Ein Tag darf je Foto nur einmal vorkommen; Groß- und Kleinschreibung werden dabei nicht unterschieden. Leerzeichen am Anfang und Ende werden entfernt; ein Emoji zählt als ein Zeichen (A-19). Verstößt eine Zuweisung dagegen, muss das System sie ablehnen, den Grund anzeigen und das Foto unverändert lassen. | muss | Geschäftsregel | UC-10 · CR-1.3 · A-19 | S2 · S1 |
| FA-14 | Das System muss der Nutzer:in die Möglichkeit bieten, einen Tag von einem Foto zu entfernen. | muss | Use Case | UC-10 · CR-1.3 | S2 · S1 |
| FA-15 | Das System muss der Nutzer:in die Möglichkeit bieten, die Fotos des geöffneten Albums nach einem Tag zu filtern; dabei muss das System die Anzahl der Fotos im geöffneten Album anzeigen, die den Tag tragen. Der Tag wird aus den Tags der Fotos des geöffneten Albums gewählt, Groß- und Kleinschreibung werden nicht unterschieden; die Auswahl „Alle“ hebt den Filter auf (A-20, A-21). | muss | Use Case | UC-11 · CR-1.4 · A-20 · A-21 | S2 · S1 |

### 3.4 Neue Akzeptanzkriterien

Format wie in REQUIREMENTS.md, Abschnitt 6. Die Teamentscheidungen A-17 bis A-22 (Abschnitt 4) sind eingearbeitet.

**FA-03 · Dieselbe Datei in einem weiteren Album (A-18)**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-03.5 | Normal | Foto X mit Titel „Strand“ liegt in Album A; Album B ist geöffnet | Nutzer:in fügt über „Foto hinzufügen“ eine Datei mit demselben Inhalt wie Foto X hinzu | Album B enthält Foto X mit Titel „Strand“; in der Ablage liegt die Bilddatei von Foto X genau einmal |

**FA-05 · Titel und Beschreibung gehören zum Foto (CR-1.1)**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-05.7 | Normal | Foto X ohne Titel liegt in Album A und Album B | Nutzer:in gibt in Album A den Titel „Strand“ ein und speichert | Foto X hat auch in Album B den Titel „Strand“ |

**FA-09 · Album löschen (CR-1.2)**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-09.5 | Normal | Foto X mit Titel „Strand“ liegt in Album A und Album B | Nutzer:in wählt bei Album A „Löschen“ und bestätigt die Rückfrage | Album A ist gelöscht; Album B enthält Foto X weiter mit Titel „Strand“ |
| AK-09.6 | Normal | Album A enthält Foto X und Foto Y; Foto X liegt auch in Album B, Foto Y nur in Album A | Nutzer:in wählt bei Album A „Löschen“ und bestätigt die Rückfrage | Album A ist gelöscht; Foto Y ist endgültig gelöscht, in der Ablage liegen keine Bilddaten von Foto Y mehr; Album B enthält Foto X unverändert |

**FA-10 · Foto entfernen (CR-1.2)**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-10.5 | Normal | Foto X mit Titel „Strand“ liegt in Album A und Album B; Album A ist geöffnet | Nutzer:in entfernt Foto X und bestätigt die Rückfrage | Album A enthält Foto X nicht mehr; Album B enthält Foto X weiter mit Titel „Strand“ |
| AK-10.6 | Normal | Foto X liegt nur in Album A; Album A ist geöffnet | Nutzer:in entfernt Foto X und bestätigt die Rückfrage | Album A enthält Foto X nicht mehr; Foto X ist endgültig gelöscht, in der Ablage liegen keine Bilddaten von Foto X mehr |

**FA-11 · Foto in weiteres Album aufnehmen**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-11.1 | Normal | Foto X liegt in Album A; Album B hat 2 Fotos | Nutzer:in nimmt Foto X in Album B auf | Album B hat 3 Fotos, darunter Foto X; Album A ist unverändert; in der Ablage liegt die Bilddatei von Foto X genau einmal |
| AK-11.2 | Grenze | Foto X liegt in Album A; Album B hat 99 Fotos | Nutzer:in nimmt Foto X in Album B auf | Foto X wird aufgenommen; Album B hat 100 Fotos |
| AK-11.3 | Fehler | Foto X liegt in Album A; Album B hat 100 Fotos | Nutzer:in nimmt Foto X in Album B auf | abgelehnt; Hinweis, dass das Album voll ist; Album B hat weiter 100 Fotos |
| AK-11.4 | Fehler | Foto X liegt in Album A und Album B | Nutzer:in nimmt Foto X erneut in Album B auf | abgelehnt; Hinweis, dass das Foto schon im Album ist; Anzahl in Album B unverändert |
| AK-11.5 | Normal | Foto X mit Titel „Strand“ und Beschreibung „Sommer“ liegt in Album A | Nutzer:in nimmt Foto X in Album B auf | Foto X hat in Album B den Titel „Strand“ und die Beschreibung „Sommer“ |

Dieselbe Datei über „Foto hinzufügen“ in ein weiteres Album: AK-03.5 (A-18).

**FA-12 · entfällt (A-17)**

Keine eigenen AK; das endgültige Löschen eines Fotos ohne Album prüfen AK-09.6 und AK-10.6.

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
| AK-13.10 | Normal | Foto A ohne Tags | Nutzer:in weist den Tag „ Strand “ (mit Leerzeichen am Rand) zu | Foto A hat den Tag „Strand“ |
| AK-13.11 | Fehler | Foto A ohne Tags | Nutzer:in weist einen Tag zu, der nur aus Leerzeichen besteht | abgelehnt; Hinweis, dass der Tag nicht leer sein darf; Foto A hat weiter keine Tags |
| AK-13.12 | Grenze | Foto A ohne Tags | Nutzer:in weist einen Tag aus genau 20 Emojis zu | Foto A hat diesen Tag |
| AK-13.13 | Grenze | Foto A ohne Tags | Nutzer:in weist einen Tag aus 21 Emojis zu | abgelehnt; Hinweis, dass der Tag zu lang ist; Foto A hat weiter keine Tags |
| AK-13.14 | Normal | Foto X ohne Tags liegt in Album A und Album B | Nutzer:in weist Foto X in Album A den Tag „Strand“ zu | Foto X hat auch in Album B den Tag „Strand“ |
| AK-13.15 | Fehler | Foto A mit 5 Tags, darunter „Strand“ | Nutzer:in weist den Tag „strand“ zu | abgelehnt; Hinweis, dass das Foto den Tag schon hat (nicht, dass es zu viele Tags hat, A-22); Foto A hat weiter dieselben 5 Tags |

**FA-14 · Tag entfernen**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-14.1 | Normal | Foto A mit den Tags „Strand“ und „Sommer“ | Nutzer:in entfernt den Tag „Strand“ | Foto A hat nur noch den Tag „Sommer“ |
| AK-14.2 | Grenze | Foto A mit dem einzigen Tag „Strand“ | Nutzer:in entfernt den Tag „Strand“ | Foto A hat keine Tags |
| AK-14.3 | Grenze | Foto A mit 5 Tags | Nutzer:in entfernt einen Tag und weist danach einen neuen Tag zu | Foto A hat wieder 5 Tags, darunter den neuen |
| AK-14.4 | Normal | Foto A mit dem Tag „Strand“ | Nutzer:in entfernt den Tag „Berg“, den Foto A nicht hat | keine Meldung; Foto A hat weiter nur den Tag „Strand“ (A-22) |

Fehlerfall: CR-1.3 nennt keinen fachlichen Ablehnungsgrund; ein gescheitertes Speichern ist durch NFA-02 abgedeckt.

**FA-15 · Nach Tag filtern**

| ID | Art | Given | When | Then |
|---|---|---|---|---|
| AK-15.1 | Normal | Album A mit 3 Fotos ist geöffnet; 2 davon haben den Tag „Strand“ | Nutzer:in filtert nach „Strand“ | die 2 Fotos mit dem Tag werden angezeigt; Anzahl der Treffer: 2 |
| AK-15.2 | Grenze | Album A mit 3 Fotos ist geöffnet; alle 3 haben den Tag „Strand“ | Nutzer:in filtert nach „Strand“ | alle 3 Fotos werden angezeigt; Anzahl der Treffer: 3 |
| AK-15.3 | Normal | Album A mit 2 Fotos ist geöffnet, eines davon mit dem Tag „Strand“; Album B enthält ein weiteres Foto mit dem Tag „Strand“ | Nutzer:in filtert in Album A nach „Strand“ | nur das Foto aus Album A wird angezeigt; Anzahl der Treffer: 1 |
| AK-15.4 | Normal | Album A mit 3 Fotos ist geöffnet; Foto 1 hat den Tag „Strand“, Foto 2 den Tag „strand“, Foto 3 keinen Tag | Nutzer:in filtert nach „Strand“ | Foto 1 und Foto 2 werden angezeigt; Anzahl der Treffer: 2 |
| AK-15.5 | Normal | Album A mit 3 Fotos ist geöffnet; Foto 1 hat den Tag „Strand“, Foto 2 den Tag „Berg“, Foto 3 keinen Tag; Album B enthält ein Foto mit dem Tag „Ski“ | Nutzer:in öffnet die Auswahl des Filters | zur Auswahl stehen „Alle“, „Berg“ und „Strand“, nicht „Ski“ |
| AK-15.6 | Normal | Album A mit 3 Fotos ist geöffnet und nach „Strand“ gefiltert, 1 Treffer | Nutzer:in wählt im Filter „Alle“ | alle 3 Fotos werden angezeigt |

Weil der Tag aus den vorhandenen Tags des Albums gewählt wird, gibt es keinen Filter ohne Treffer (A-21).

### 3.5 Geprüft, laut CR-1 unverändert

- **AE-01, FA-04, AK-04.1–04.3:** bleiben; laut CR-1 zählt ein Foto in jedem Album, in dem es liegt.
- **FA-03, AK-03.1–03.4:** bleiben; laut CR-1 gilt die Duplikatregel je Album. AK-03.3 bleibt gültig: Nach A-18 wird das vorhandene Foto aufgenommen (AK-03.5).
- **AK-05.1–05.6:** bleiben; FA-05 steht in 3.1, neu ist AK-05.7.
- **AK-09.1:** Der Wortlaut bleibt (CR-1: alle bisherigen AK bleiben gültig). „samt seinen 3 Fotos gelöscht“ gilt nach A-17 für Fotos, die in keinem anderen Album liegen; liegen sie auch in einem anderen Album, gilt AK-09.5.
- **AK-09.3, 09.4, 10.3, 10.4:** Der Wortlaut bleibt und ist nach A-17 weiter prüfbar: Fotos, die danach in keinem Album mehr liegen, werden mit ihren Bilddaten gelöscht.
- **FA-01, FA-02, AK-01.x, AK-02.x, A-13:** bleiben; das Hinzufügen einer Datei ändert sich nicht.
- **FA-06, FA-08, A-04, A-06:** bleiben; Albumnamen sind nicht betroffen.
- **FA-07, A-08, A-16, AK-07.x:** bleiben; das Filtern ist eine eigene Anforderung (FA-15).
- **NFA-01, A-09, A-10, A-14:** bleiben; die Messung gilt für ein Album mit 100 Fotos ohne Filter.
- **NFA-02:** bleibt; gilt auch für die neuen Aktionen (FA-11 bis FA-15).
- **NFA-05, A-11:** bleiben.
- **A-01, A-02, A-03, A-15, AE-02, AE-04, AE-05:** bleiben.
- **KS-02, KS-03, AK-KS-01.1:** bleiben.

## 4. Teamentscheidungen zu CR-1

Der Auftraggeber kann nicht mehr gefragt werden, und REQUIREMENTS.md 3.3 nennt keine offenen Fragen. Die Punkte, die CR-1 offen lässt, legt deshalb das Team selbst fest, als Annahmen mit der nächsten freien Nummer nach A-16 (Review zu #149). In der ersten Fassung standen sie als Fragen F-01 bis F-08.

| ID | Entscheidung | Begründung | betrifft |
|---|---|---|---|
| A-17 | Liegt ein Foto nach dem Entfernen aus einem Album oder nach dem Löschen eines Albums in keinem Album mehr, wird es mit der bestehenden Rückfrage endgültig gelöscht, samt seinen Bilddaten. Eine eigene Aktion „Foto endgültig löschen“ und eine Ansicht für Fotos ohne Album gibt es nicht. (früher F-01, F-02, F-04) | CR-1: alle bisherigen AK bleiben gültig; so bleiben AK-09.1, 09.3, 09.4, 10.3 und 10.4 wörtlich prüfbar. CR-1.2 Satz 2 („nach Bestätigung endgültig gelöscht“) ist durch die bestehende Rückfrage erfüllt. | AE-03 · FA-09 · FA-10 · NFA-04 · UC-04 · UC-06 · FA-12 und UC-09 entfallen · AK-09.6 · AK-10.6 |
| A-18 | Fügt die Nutzer:in über „Foto hinzufügen“ eine Datei zu einem Album hinzu, die schon als Foto in einem anderen Album liegt (gleicher Inhalt, A-05), wird das vorhandene Foto aufgenommen, wie bei FA-11. (früher F-03) | Die Datei liegt so nur einmal vor (CR-1.1); AK-03.3 bleibt gültig. | A-05 · FA-03 · FA-11 · UC-05 · AK-03.3 · AK-03.5 |
| A-19 | Bei einem Tag werden Leerzeichen am Anfang und Ende entfernt; ein Tag nur aus Leerzeichen gilt als leer. Ein Emoji zählt als ein Zeichen. (früher F-05, F-06) | einheitlich mit Albumname (A-04) sowie Titel und Beschreibung (A-15) | FA-13 · NFA-03 · AK-13.10 bis 13.13 |
| A-20 | Beim Filtern nach Tag werden Groß- und Kleinschreibung nicht unterschieden. (früher F-07) | passt zur Eindeutigkeitsregel aus CR-1.3 („ohne Unterschied bei Groß-/Kleinschreibung“) | FA-15 · UC-11 · AK-15.4 |
| A-21 | Der Tag zum Filtern wird aus den vorhandenen Tags der Fotos des geöffneten Albums gewählt; die Auswahl „Alle“ hebt den Filter auf. Einen Filter ohne Treffer gibt es dadurch nicht. (früher F-08) | keine Tippfehler beim Filtern; CR-1.4 verlangt nur das Filtern und die Trefferzahl | FA-15 · UC-11 · AK-15.5 · AK-15.6 |
| A-22 | Für Tags gilt außerdem: (a) Beim Zuweisen wird erst geprüft, ob das Foto den Tag schon hat, dann die Anzahl; angezeigt wird nur der erste Grund. (b) Einen Tag zu entfernen, den das Foto nicht hat, ändert nichts und ist kein Fehler. | festgestellt im Review zu #169: (a) wie A-13 beim Hinzufügen nur ein Grund, der genauere zuerst; (b) das Ziel „Foto hat den Tag nicht“ ist schon erreicht | FA-13 · FA-14 · AK-13.15 · AK-14.4 |

## 5. Architektur und Datenmodell

Grundlage: [ARCHITECTURE.md](ARCHITECTURE.md), [ADR-005](docs/adr/ADR-005-foto-eigenes-objekt.md) und der Code auf `main`. ARCHITECTURE.md, Diagramme und Code sind noch nicht geändert. Kernentscheidung (ADR-005): `Photo` wird ein eigenes Objekt mit eigener Speicherung, `Album` verweist nur noch auf seine Fotos, je Foto gibt es genau eine Bildkopie.

### 5.1 Betroffene Klassen und Ports

| Klasse | Schicht | was ändert sich | Quelle | hängt ab von |
|---|---|---|---|---|
| `Album` | Domäne | Komposition wird Verweis: hält `PhotoId` und `ContentHash` statt `Photo`; `restore`, `photos()`, `removePhoto` ändern sich, `describePhoto` entfällt (1.2). 100 Fotos und Duplikatregel bleiben hier | CR-1.1 · AE-01 · A-05 | – |
| `Photo` | Domäne | eigenes Objekt mit eigener Speicherung; `describe` wird öffentlich; neu: Tags hinzufügen und entfernen, Konstante für höchstens 5 Tags (NFA-03) | CR-1.1 · CR-1.3 · FA-13 · FA-14 · A-19 | – |
| `AlbumRepository` | Anwendung (Port) | Methoden bleiben; im gespeicherten Album stehen nur noch Verweise | CR-1.1 | – |
| `PhotoStorage` | Anwendung (Port) | Methoden bleiben; Bedeutung neu: eine Kopie je Foto statt je Album (Javadoc verweist auf A-07) | CR-1.1 · A-07 | – |
| `ImageInspector` | Anwendung (Port) | unverändert | – | – |
| `AddPhotoUseCase` | Anwendung | speichert zusätzlich das Foto über den neuen Port `PhotoRepository`; schreibt künftig Bildkopie, Fotodatei und Albumdatei (Reihenfolge für NFA-02 neu festzulegen). Bei gleichem Inhalt nimmt er das vorhandene Foto auf (A-18), statt ein neues anzulegen; dafür sucht er im `PhotoRepository` nach dem Hash. Gibt es mehrere Fotos mit diesem Hash, nimmt er das mit der kleinsten `PhotoId` (5.3) | CR-1.1 · NFA-02 · A-18 | – |
| `RemovePhotoUseCase` | Anwendung | entfernt den Verweis aus dem Album; liegt das Foto danach in keinem Album mehr, löscht er Fotodatei und Bildkopie (A-17), sonst bleiben beide | CR-1.2 · FA-10 · A-17 | – |
| `DeleteAlbumUseCase` | Anwendung | prüft für jedes Foto, ob es noch in einem anderen Album liegt; wenn ja, bleibt es dort, sonst löscht er Fotodatei und Bildkopie (A-17) | CR-1.2 · FA-09 · AE-03 · A-17 | – |
| `DescribePhotoUseCase` | Anwendung | lädt und speichert das Foto statt des Albums | CR-1.1 · FA-05 | – |
| `ShowAlbumUseCase` | Anwendung | lädt die Fotos eines Albums über die Verweise; eventuell Filter nach Tag, ohne Unterschied bei Groß-/Kleinschreibung, mit den Tags des Albums als Auswahl (A-20, A-21) | FA-07 · FA-15 | – |
| `CleanUpCopiesUseCase` | Anwendung | behält Fotodateien und Bildkopien nur für Fotos, die in mindestens einem Album liegen. Verwaiste Dateien unter `photo-data/` und `photos/` entfernt er beim Start; NFA-04 gilt auch für Titel, Beschreibung und Tags (A-17) | NFA-04 · ADR-005 · A-17 | – |
| `Reason`, `ErrorTranslator` | Anwendung | neue Gründe und Exceptions für Tags (zu viele, zu lang, leer, schon vorhanden) | FA-13 · A-19 | – |
| `AlbumJson`, `FileAlbumRepository` | Infrastruktur | Format Version 2 und Migration (5.3). Eine Albumdatei mit unbekannter `formatVersion` darf nicht als defekt übersprungen werden: `findAll` überspringt heute defekte Dateien, der Abgleich beim Start hielte deren Kopien dann für übrig und löschte sie | CR-1.1 · NFA-04 | – |
| `FilePhotoStorage` | Infrastruktur | nur Javadoc („jede Kopie gehört zu genau einem Foto in genau einem Album“) | CR-1.1 | – |
| `PhotoAlbumApp`, `AlbumView`, `PhotoDescriptionDialog` | Oberfläche | Tags zuweisen und entfernen, nach Tag filtern (Auswahl aus den Tags des Albums, „Alle“ hebt den Filter auf), Foto in weiteres Album aufnehmen. Eine eigene Ansicht für Fotos ohne Album gibt es nicht (A-17) | FA-11 · FA-13 bis FA-15 · A-21 | – |
| `Main` | Composition Root | verdrahtet seit #55 alle Objekte und ruft beim Start `CleanUpCopiesUseCase` auf. Neu: Davor ruft `Main` einmal die Migration auf (5.3) | ADR-001 · ADR-005 | – |

### 5.2 Neue Klassen

Die Namen sind ein Vorschlag. Das Wertobjekt für Tags heißt `PhotoTag` (umgesetzt in #169).

| Klasse | Schicht | Aufgabe | Quelle | hängt ab von |
|---|---|---|---|---|
| `PhotoTag` (zuerst als `Tag` vorgeschlagen; umbenannt in #169, weil sich `Tag` in den Tests mit JUnits `@Tag` überdecken würde) | Domäne | Wertobjekt: 1–20 Zeichen, Konstante `MAX_LENGTH`; Vergleich ohne Unterschied bei Groß-/Kleinschreibung | CR-1.3 · FA-13 · NFA-03 · A-19 | – |
| `PhotoRepository` | Anwendung (Port) | Fotos speichern, finden, löschen | ADR-005 | – |
| `FilePhotoRepository`, `PhotoJson` | Infrastruktur | eine JSON-Datei je Foto (5.3) | ADR-005 | – |
| `InMemoryPhotoRepository` | Test | Ersatz für den Port in Tests (wie `InMemoryAlbumRepository`, ADR-001) | ADR-001 | – |
| `AddPhotoToAlbumUseCase` | Anwendung | UC-08 Foto in weiteres Album aufnehmen | FA-11 | – |
| `AssignTagUseCase`, `RemoveTagUseCase` | Anwendung | UC-10 Tags zuweisen und entfernen | FA-13 · FA-14 · A-19 | – |
| Filtern nach Tag | Anwendung | UC-11; eigener Use Case oder Methode in `ShowAlbumUseCase` | FA-15 · A-20 · A-21 | – |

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
| gleicher Inhalt in mehreren Alben | wird bei der Migration nicht zusammengelegt, weil die Fotos verschiedene Titel haben können. Nach der Migration kann es deshalb mehrere Fotos mit gleichem Inhalt geben. Fügt die Nutzer:in diese Datei erneut über „Foto hinzufügen“ hinzu (A-18), nimmt `AddPhotoUseCase` das Foto mit der kleinsten `PhotoId` (als Text verglichen) auf, damit das Ergebnis nicht von der Reihenfolge der Dateien abhängt. |
| unbekannte `formatVersion` | die Datei wird nicht übersprungen; der Abgleich beim Start löscht dann nichts |

### 5.4 ADRs

| ADR | Ergebnis |
|---|---|
| [ADR-001](docs/adr/ADR-001-repository.md) Speicher hinter Interfaces | gültig; der neue Port `PhotoRepository` folgt demselben Prinzip |
| [ADR-002](docs/adr/ADR-002-kopie-je-album.md) Kopie je Album | **ungültig**, Status „ersetzt durch ADR-005“; CR-1.1 verlangt, die Datei nur einmal zu speichern. Betrifft auch `CleanUpCopiesUseCase` |
| [ADR-003](docs/adr/ADR-003-fehlerbehandlung.md) Fehlerbehandlung | gültig; `Result.warning` weiter für nicht gelöschte Kopien, wenn ein Foto ohne weiteres Album beim Entfernen oder Album-Löschen gelöscht wird (A-17) |
| [ADR-004](docs/adr/ADR-004-build-werkzeug.md) Build | gültig, nicht betroffen |
| [ADR-005](docs/adr/ADR-005-foto-eigenes-objekt.md) Foto als eigenes Objekt | neu; verworfen u. a.: Foto weiter in `album.json` einbetten und in allen Alben nachziehen |

### 5.5 Betroffene Dokumente

Nur aufgeführt, noch nicht geändert.

| Dokument | was ist betroffen |
|---|---|
| ARCHITECTURE.md, Abschnitt 1 | Komponentenübersicht: Anzahl Use Cases und Ports, Domäne um `PhotoTag`, Entwurfsziel NFA-04 („eigene Kopie je Album“) |
| ARCHITECTURE.md, Abschnitt 2 | Ports und Adapter (`PhotoRepository`, `PhotoStorage` ohne A-07), Datenablage und JSON-Beispiel, Begründung der Bildkopien (ADR-002, A-07) |
| ARCHITECTURE.md, Abschnitt 3 | Regel „Album löschen löscht seine Fotos mit“ (AE-03, Komposition); neue Tag-Regeln |
| ARCHITECTURE.md, Abschnitt 5 | Klassendiagramm-Tabelle: `Album 1 ◆— 0..100 Photo`, `Album.describePhoto`, `PhotoStorage` (A-07) |
| ARCHITECTURE.md, Abschnitte 6.1 und 6.2 | Reihenfolge beim Hinzufügen (drei Dateien), Ablauf „Album löschen“ (A-17) |
| ARCHITECTURE.md, Abschnitte 8, 9, 10 | ADR-Tabelle, Konsistenzprüfung zu ADR-002, Schwäche „jedes Foto liegt mindestens doppelt“ |
| `docs/design/klassendiagramm.svg`, `crc-karten.svg`, `komponentenuebersicht.svg` | `Album`, `Photo`, neue Klassen und Port |
| `docs/design/sequenz-foto-hinzufuegen.svg`, `sequenz-album-loeschen.svg` | Abläufe wie in ARCHITECTURE.md 6.1 und 6.2 |
| AGENTS.md | Abgleich beim Start (ADR-002), Konstante für Tags |

### 5.6 Folgen der Teamentscheidungen

Die Punkte, die CR-1 offen lässt, hat das Team in Abschnitt 4 festgelegt (A-17 bis A-22). Für die Architektur folgt daraus:

| ID | betroffene Klassen | Folge |
|---|---|---|
| A-17 | `RemovePhotoUseCase`, `DeleteAlbumUseCase`, `CleanUpCopiesUseCase` | Ein Foto ohne Album wird mit Fotodatei und Bildkopie gelöscht; `DeletePhotoPermanentlyUseCase` und eine Ansicht für Fotos ohne Album entfallen. Der Abgleich beim Start entfernt verwaiste Dateien unter `photo-data/` und `photos/` |
| A-18 | `AddPhotoUseCase`, `PhotoRepository` | gleicher Inhalt: vorhandenes Foto aufnehmen, Suche nach Hash im `PhotoRepository`; bei mehreren Treffern nach der Migration das Foto mit der kleinsten `PhotoId` |
| A-19 | `PhotoTag` | Leerzeichen am Rand entfernen, ein Emoji zählt als ein Zeichen (wie `AlbumName`, `Characters`) |
| A-20, A-21 | `PhotoTag`, `ShowAlbumUseCase` bzw. Filter-Use-Case, `AlbumView` | Vergleich ohne Groß-/Kleinschreibung; Auswahl aus den Tags des Albums, „Alle“ hebt den Filter auf |

## 6. Tests, Risiken, Aufwand und Reihenfolge

CR-1 ist perfektive Wartung (Folie 9): neue Funktionen auf Wunsch des Auftraggebers. Abgesichert wird sie durch neue Tests je AK (6.2) und die bestehende Testsuite als Regression (6.1).

Grundlage: alle Tests in `src/test` auf `main`, die Teamentscheidungen A-17 bis A-22 (Abschnitt 4), Abschnitt 5 und [ADR-005](docs/adr/ADR-005-foto-eigenes-objekt.md). Tests, Code und Karten sind noch nicht geändert.

### 6.1 Tests, die rot werden

Gründe: **K** – kompiliert nicht mehr (Signatur ändert sich nach 5.1); **V** – die Prüfung widerspricht CR-1 bzw. ADR-005; **P** – hängt von einer offenen Entwurfsfrage ab (6.7).

Kompiliert eine einzige Testdatei nicht, ist `./mvnw verify` für alle Tests rot. Die Anpassungen der Kategorie K müssen deshalb im selben PR wie die Codeänderung liegen.

| Klasse#Methode (AK) | Grund | anpassen oder ersetzen |
|---|---|---|
| `AlbumTest#tooLongTitleKeepsOldTitle` (AK-05.3) | K: `Album.describePhoto` entfällt | ersetzen durch einen Test in `PhotoTest` (Titel mit 101 Zeichen ohne Emoji; bisher nur mit Emojis in `PhotoTest#rejectsTitleWithTooManyEmojis`) |
| `AlbumTest#removesPhoto` (AK-10.1) | K: `removePhoto` gibt einen Verweis statt `Photo` zurück | anpassen |
| `AddPhotoUseCaseTest`, alle 16 Tests | K: Konstruktor bekommt den Port `PhotoRepository` (5.1) | `setUp` anpassen |
| `AddPhotoUseCaseTest#allowsSamePhotoInOtherAlbum` (AK-03.3) | V: erwartet zwei Bildkopien; nach A-18 wird das vorhandene Foto aufgenommen, es gibt nur eine | anpassen: dasselbe Foto in beiden Alben, genau eine Bildkopie |
| `AddPhotoUseCaseTest#saveFailureLeavesNoTrace` (AK-NFA-02.1) | V: Hinzufügen schreibt Bildkopie, Fotodatei und Albumdatei | anpassen; neue Fehlerfälle in 6.2 |
| `DescribePhotoUseCaseTest`, alle 12 Tests | K: Konstruktor (`PhotoRepository`); Helfer `givenPhotoA` und `saved` laufen über `Album.restore` und `album.photos()` | anpassen; P-03 |
| `DescribePhotoUseCaseTest#unknownAlbum` | P: ob die `albumId` Parameter bleibt | P-03 |
| `ShowAlbumUseCaseTest`, alle 10 Tests | K: Konstruktor; die Fotos werden über die Verweise geladen (5.1), `PhotoStorage.readCopy(Photo)` braucht das Format | anpassen |
| `CleanUpCopiesUseCaseTest`, alle 5 Tests | K: Konstruktor; behält Fotodateien und Bildkopien nur für Fotos in mindestens einem Album (ADR-005, A-17); Helfer `saveAlbumWith` über `Album.restore` | anpassen |
| `CleanUpCopiesUseCaseTest#removesCopyOfDeletedAlbum` (AK-09.4), `#removesCopyOfRemovedPhoto` (AK-10.4) | nur K: fachlich gleich, weil Fotos ohne Album nach A-17 gelöscht werden | nur K anpassen, Prüfungen bleiben |
| `RemovePhotoUseCaseTest`, alle 8 Tests | K: Helfer `saveAlbum` über `Album.restore`; `PhotoStorage.deleteCopy(Photo)` braucht das Foto aus `PhotoRepository` | anpassen |
| `RemovePhotoUseCaseTest#removesPhotoAndItsCopy` (AK-10.1), `#warnsWhenCopyCannotBeDeleted` (AK-10.3), `#leftoverCopyIsRemovedOnNextStart` (AK-10.4) | nur K: fachlich gleich, Foto B liegt nur in Album A und wird nach A-17 mit seiner Kopie gelöscht | nur K anpassen, Prüfungen bleiben |
| `DeleteAlbumUseCaseTest`, alle 7 Tests | K: wie `RemovePhotoUseCaseTest` | anpassen |
| `DeleteAlbumUseCaseTest#deletesAlbumWithItsCopies` (AK-09.1), `#warnsWhenOneCopyCannotBeDeleted` (AK-09.3), `#leftoverCopyIsRemovedOnNextStart` (AK-09.4) | nur K: fachlich gleich, die Fotos liegen nur in Album A und werden nach A-17 mitgelöscht | nur K anpassen, Prüfungen bleiben |
| `RenameAlbumUseCaseTest`, alle 11 Tests | K: nur der Helfer `saveAlbum` (`Album.restore` mit Fotos) | Helfer anpassen, Prüfungen bleiben |
| `FileAlbumRepositoryTest`, alle 13 Tests | K: Helfer `photo` und `album` über `Photo.restore` und `Album.restore` | Helfer anpassen |
| `FileAlbumRepositoryTest#savedAlbumSurvivesRestart` | V: `assertSameAlbum` vergleicht Format, Größe, Titel und Beschreibung im Album | anpassen (nur `id` und `hash`); der Rest in `FilePhotoRepositoryTest` |
| `FileAlbumRepositoryTest#writesDocumentedFields` | V: erwartet `format`, `sizeBytes`, `title`, `description` in der Albumdatei | ersetzen durch die Felder von Version 2 (5.3) |
| `FileAlbumRepositoryTest#saveOverwritesPreviousState` | P: `album.addPhoto(Photo)` | P-01 |
| `AlbumTest#addsPhotoAtTheEnd`, `#rejectsDuplicateContent`, `#allowsSameContentInOtherAlbum`, `#acceptsHundredthPhoto`, `#rejectsHundredAndFirstPhoto`, `#reportsDuplicateBeforeFullAlbum` | P: `album.addPhoto(Photo)` | P-01 |
| Testhelfer `InMemoryAlbumRepository.copy` | K: `Photo.restore` für jedes `album.photos()` | anpassen |
| Testhelfer `TestPhotos.albumWith` (in allen `AlbumTest`-Tests und in `AddPhotoUseCaseTest`) | P: `album.addPhoto(Photo)` | P-01 |
| `AlbumPersistenceIntegrationTest#albumAndCopiesSurviveRestart`, `#deletingAlbumRemovesOnlyItsCopies` (#69, NFA-04) | V: lesen nach dem Neustart `Photo::title` aus dem Album über `FileAlbumRepository`; nach ADR-005 liegt der Titel in der Fotodatei. Dazu K: neue Konstruktoren von `AddPhotoUseCase`, `DescribePhotoUseCase`, `DeleteAlbumUseCase` | anpassen und auf `FilePhotoRepository` erweitern. Das ist der einzige echte Neustart-Test, beim Anpassen darf keine Prüfung verloren gehen (R-06) |
| `FileInputSecurityTest` (aus #153) | K: nutzt `Album.restore` und `Photo.restore` | Aufrufe anpassen, Prüfungen bleiben |

Bleiben grün: `AlbumNameTest`, `CreateAlbumUseCaseTest`, `FileImageInspectorTest`, `DomainIndependenceTest`, `FilePhotoStorageTest`, `DataDirectoryTest`, `LayerDependencyTest` (die letzten beiden seit #55). Ebenso `PhotoTest#rejectsTitleWithTooManyEmojis`, `#rejectsDescriptionWithTooManyEmojis` und `#acceptsEmptyTitleAndDescription`, weil die bisherige `Photo.restore`-Variante ohne Tags bleibt (P-02). In `FilePhotoStorageTest#storesCopyUnderPhotoId` nennt der `@DisplayName` „A-07“, das entfällt; den Namen anpassen, die Prüfung bleibt. Testhelfer `FakePhotoStorage` und `FakeImageInspector` bleiben unverändert, weil `PhotoStorage` und `ImageInspector` ihre Methoden behalten.

Angepasste Tests behalten ihre AK-ID; keine Prüfung wird gelöscht oder abgeschwächt (AGENTS.md). Jede Anpassung wird im PR begründet (#86).

### 6.2 Neue Tests

Testname oder `@DisplayName` nennt die AK-ID (AGENTS.md). Die Klassennamen folgen den Vorschlägen aus 5.2.

**Je neuer bzw. geänderter AK (3.4)**

| AK | Testklasse | geprüft wird |
|---|---|---|
| AK-03.5 | `AddPhotoUseCaseTest` | dieselbe Datei in Album B: vorhandenes Foto mit Titel aufgenommen, genau eine Bildkopie (A-18) |
| AK-05.7 | `DescribePhotoUseCaseTest` | Titel in Album A geändert, in Album B sichtbar |
| AK-09.5 | `DeleteAlbumUseCaseTest` | Album A gelöscht, Foto in Album B mit Titel bleibt, Bildkopie bleibt |
| AK-09.6 | `DeleteAlbumUseCaseTest` | Album A gelöscht; Foto nur in Album A mit Fotodatei und Bildkopie gelöscht, Foto auch in Album B bleibt (A-17) |
| AK-10.5 | `RemovePhotoUseCaseTest` | Foto aus Album A entfernt, in Album B unverändert, Bildkopie bleibt |
| AK-10.6 | `RemovePhotoUseCaseTest` | Foto nur in Album A entfernt: Fotodatei und Bildkopie gelöscht (A-17) |
| AK-11.1 | `AddPhotoToAlbumUseCaseTest` | Album B hat 3 Fotos, Album A unverändert, genau eine Bildkopie |
| AK-11.2, AK-11.3 | `AddPhotoToAlbumUseCaseTest`, `AlbumTest` | 100. Foto angenommen, 101. abgelehnt (`Album.MAX_PHOTOS`) |
| AK-11.4 | `AddPhotoToAlbumUseCaseTest`, `AlbumTest` | Foto schon im Album: abgelehnt, Anzahl unverändert |
| AK-11.5 | `AddPhotoToAlbumUseCaseTest` | Titel und Beschreibung in Album B dieselben |
| AK-13.1 bis AK-13.13, AK-13.15 | `PhotoTagTest` (Länge, leer), `PhotoTest` (Anzahl, Duplikat ohne Groß-/Kleinschreibung), `AssignTagUseCaseTest` (Ablauf, Meldung aus `Result`, Foto unverändert bei Fehler) | Normal-, Grenz- und Fehlerfälle wie in 3.4, auch Leerzeichen am Rand und Emojis (A-19) |
| AK-13.14 | `AssignTagUseCaseTest` | Tag in Album A zugewiesen, hängt auch in Album B am Foto |
| AK-14.1 bis AK-14.4 | `PhotoTest`, `RemoveTagUseCaseTest` | Tag entfernt, letzter Tag entfernt, wieder 5 Tags nach Entfernen und Zuweisen, fehlender Tag ändert nichts (A-22) |
| AK-15.1 bis AK-15.6 | Test zum Filtern nach Tag (`ShowAlbumUseCaseTest` oder eigener Use Case, 5.2) | Treffer und Anzahl nur im geöffneten Album; ohne Groß-/Kleinschreibung; Auswahl aus den Tags des Albums; „Alle“ hebt den Filter auf (A-20, A-21) |

**Je neuer Klasse und Festlegung (5.2, 5.3)**

| Test | geprüft wird | Quelle |
|---|---|---|
| `PhotoTagTest` | 1 bzw. 20 Zeichen erlaubt, 0 und 21 abgelehnt; Konstante `MAX_LENGTH`; Vergleich ohne Groß-/Kleinschreibung | FA-13, NFA-03 |
| `PhotoTest` | `Photo.restore` mit 6 Tags wird abgelehnt | P-02 |
| `PhotoTest` | Konstante für höchstens 5 Tags; Titel mit 101 Zeichen (ersetzt `AlbumTest#tooLongTitleKeepsOldTitle`) | NFA-03, AK-05.3 |
| `FilePhotoRepositoryTest` | eine Datei je Foto unter `photo-data/<photoId>.json`; Neustart; Speichern über eine temporäre Datei, bei Fehler alter Stand; nichts unter `photos/` | ADR-005, NFA-02 |
| `AddPhotoUseCaseTest` | Speichern der Fotodatei scheitert: Album unverändert, keine Bildkopie übrig | NFA-02 |
| `CleanUpCopiesUseCaseTest` | behält Fotodatei und Bildkopie eines Fotos, das in mehreren Alben liegt; entfernt verwaiste Dateien unter `photo-data/` und `photos/` | ADR-005, NFA-04, A-17 |
| `AddPhotoUseCaseTest` | nach der Migration gibt es zwei Fotos mit gleichem Hash: hinzugefügt wird das Foto mit der kleinsten `PhotoId` | 5.3, A-18 |
| Test der Migration | Version 1 wird Version 2 mit derselben `PhotoId`; unterbrochene Migration ergibt beim nächsten Lauf dasselbe; unbekannte `formatVersion` wird nicht übersprungen, Abgleich löscht dann nichts; Bildkopien bleiben | ADR-005, 5.3 |
| Integrationstest mit alter Beispieldatei | Albumdatei Version 1 und Bildkopien; nach Migration und Abgleich sind alle Fotos mit Titel und Beschreibung lesbar, keine Kopie gelöscht | #87, NFA-04 |

**Mindestzahl der Tests für die neuen Entscheidungen (Folie 8):** Je Entscheidung ein Test für ja und einer für nein, also Anzahl Entscheidungen + 1. Für `PhotoTag` (leer, zu lang) und `Photo.assignTag` (höchstens 5 Tags, Duplikat ohne Groß-/Kleinschreibung) sind das mindestens 3 bzw. 3 Tests; die AK in 3.4 decken das ab.

### 6.3 Risiken

Gegenmaßnahmen, die nicht in ADR-005 stehen, sind Vorschläge und im Team abzustimmen.

| Nr. | Risiko | Gegenmaßnahme | Bezug |
|---|---|---|---|
| R-01 | Migration und Abgleich beim Start löschen Kopien: läuft der Abgleich vor oder ohne vollständige Migration, hält er Kopien migrierter Fotos für übrig | Reihenfolge nach ADR-005 (Migration vor dem Abgleich); Vorschlag: Abgleich nur, wenn die Migration fehlerfrei war; Integrationstest mit alter Beispieldatei (6.2) | ADR-005, NFA-04 |
| R-02 | Eine defekte Albumdatei wird von `findAll` übersprungen (`FileAlbumRepositoryTest#findAllSkipsBrokenFile`), und `CleanUpCopiesUseCase` löscht beim nächsten Start alle Bildkopien dieses Albums, ohne dass sich das rückgängig machen lässt. Das betrifft schon den heutigen Stand, unabhängig von der unbekannten `formatVersion` (5.1); künftig auch defekte Fotodateien | Fehler-Issue #172: der Abgleich löscht nichts, wenn eine Datei nicht gelesen werden kann; Test dazu. Vor dem Tag v1.0.0 beheben oder in CHANGELOG.md unter „Known limitations“ aufnehmen (#77 ist geschlossen) | NFA-04, 5.1, #172 |
| R-03 | NFA-02 bei drei Dateien: Absturz zwischen Bildkopie, Fotodatei und Albumdatei hinterlässt Reste oder ein Album verweist auf ein fehlendes Foto | Reihenfolge in ARCHITECTURE.md 6.1 festlegen (ADR-005); bei Fehler zurücklöschen wie bisher (ADR-003); Fehlerfall je Datei testen | NFA-02, ADR-003 |
| R-05 | `Album` zu ändern bricht die Kompilierung fast aller Tests (6.1); #86 überschreitet 400 Zeilen | #86 in drei Teile aufteilen, Refactoring und fachliche Änderung getrennt (6.5, 6.6) | #86, Folie 10 |
| R-06 | CR-1: alle bisherigen AK bleiben gültig; Tests werden beim Anpassen abgeschwächt | AK-ID behalten, keine Prüfung löschen; Anpassung im PR begründen; Review liest die Tests | AGENTS.md, CR-1 |
| R-08 | Zwischenstand auf `main`: nach #86 kompiliert `AlbumJson` nicht ohne Anpassung, vor #87 gibt es kein Format Version 2 | in #86 `AlbumJson` nur so weit anpassen, dass es kompiliert, oder #86 und #87 direkt nacheinander mergen; kein Release zwischen #86 und #87 | #86, #87 |
| R-09 | NFA-01: ein Album öffnen liest bis zu 100 Fotodateien statt einer Albumdatei | Messung nach A-14 wiederholen (#73) | NFA-01, A-14 |
| R-10 | Aufwand gegen Termin: 6.4 schätzt rund 50 Stunden; bis zur Abgabe am 07.12. ist das mit fünf Personen knapp | Reihenfolge nach 6.5; Vorschlag: notfalls nach v1.1.0 verschieben, was keine AK prüft: die Diagramme aus 5.5 und die Messung NFA-01 (#73). Fachliche Teile (FA-09 bis FA-15) und die Migration werden nicht verschoben, wegen Datenverlust (R-01, R-08). Im Team abstimmen | CR-1, 6.4 |

R-04 (offene Fragen an den Auftraggeber) und R-07 (Verdrahtung in `Main`, #55) aus der ersten Fassung entfallen: Die Fragen sind als A-17 bis A-21 entschieden, und #55 ist gemergt.

### 6.4 Aufwand

| Teil | Inhalt | Stunden |
|---|---|---|
| #86 a | `PhotoTag`, Tags am `Photo`, Konstanten, `Reason` und `ErrorTranslator`, `AssignTagUseCase`, `RemoveTagUseCase`, Tests | 6 |
| #86 b1 | Refactoring ohne Verhaltensänderung: Port `PhotoRepository`, `InMemoryPhotoRepository`, Use Cases darauf umstellen | 5 |
| #86 b2 | `Album` mit Verweisen, Änderungen an sechs Use Cases nach A-17 und A-18, `AddPhotoToAlbumUseCase`, Filtern, rote Tests anpassen (6.1) | 9 |
| #87 | `FilePhotoRepository`, `PhotoJson`, `AlbumJson` Version 2, Migration, Aufruf in `Main`, Integrationstest, ARCHITECTURE.md Datenhaltung | 13 |
| #88 | Tags zuweisen und entfernen, Filter mit Auswahl und Trefferzahl, Foto in weiteres Album, manuell durchklicken | 11 |
| Doku | übrige Dokumente aus 5.5 (ARCHITECTURE.md, Diagramme, AGENTS.md) | 6 |
| **Summe** | | **50** |

Gegenüber der ersten Fassung (56 Stunden) entfallen der Puffer für die Antworten des Auftraggebers und „Foto endgültig löschen“ in der Oberfläche (A-17).

Schätzung, im Team beim Review abzustimmen.

### 6.5 Reihenfolge der Umsetzung

1. **#86 a: `PhotoTag` und Tags am `Photo`.** Begründung: hängt von keinem anderen Teil ab, keine roten Tests, erst Test, dann Code.
2. **#86 b1: Refactoring ohne Verhaltensänderung.** Port `PhotoRepository` und `InMemoryPhotoRepository` einführen, Use Cases darauf umstellen, alle Tests grün; Commit z. B. `refactor(application): introduce PhotoRepository (no behavior change)`. Begründung: Refactoring in sicheren Schritten (Folie 10), Struktur und Verhalten nicht gleichzeitig ändern (R-05).
3. **#86 b2: fachliche Änderung.** `Album` hält nur noch Verweise, Use Cases nach A-17 und A-18; die roten Tests aus 6.1 werden hier angepasst. Begründung: Grundlage für #87 und #88.
4. **#87: Dateiformat und Migration.** Begründung: hängt von #86 ab; ohne #87 gibt es kein Format Version 2, deshalb kein Release zwischen #86 und #87 (R-08).
5. **#88: Oberfläche**, parallel zu #87 nach #86. Begründung: braucht nur die Use Cases aus #86.
6. **Doku aus 5.5 und Messung NFA-01 (#73).** Begründung: beschreibt den umgesetzten Stand; Messung erst mit fertigem Format. Kann notfalls nach v1.1.0 folgen (R-10).

### 6.6 Vorschläge zur Anpassung der Karten #86 bis #88

**#86 B6-08 Domäne und Use Cases**
- Liste der roten Tests aus 6.1 aufnehmen; jede Anpassung im PR begründen.
- Aufteilen in #86 a (`PhotoTag`, Tags, Tag-Use-Cases), #86 b1 (Refactoring: `PhotoRepository` ohne Verhaltensänderung) und #86 b2 (`Album` mit Verweisen, Use Cases nach A-17 und A-18), damit jeder PR unter 400 Zeilen bleibt und Struktur und Verhalten getrennt geändert werden (R-05, Folie 10).
- Ergänzen: Port `PhotoRepository` mit `InMemoryPhotoRepository`; neue Gründe in `Reason`; Konstanten nach NFA-03; `CleanUpCopiesUseCase` behält die Kopien aller gespeicherten Fotos (ADR-005).
- Ergänzen: `AlbumJson` nur so weit anpassen, dass der Build grün bleibt, oder mit #87 abstimmen (R-08).
- Teamentscheidungen A-17 bis A-22 umsetzen; Entwurfsfragen P-01 und P-03 vorher im Team klären.

**#87 B6-09 Dateiformat und Migration**
- **Abweichung zu ADR-005:** Die Karte sagt „Migration alter Dateien beim Laden“, ADR-005 sagt „Beim Start migriert die App einmal, bevor sie die Kopien abgleicht“. Vorschlag nach ADR-005: Migration einmal beim Start in `Main`, vor `CleanUpCopiesUseCase`; nicht beim Laden in `FileAlbumRepository`. Im Team bestätigen und die Karte anpassen.
- Ergänzen: `FilePhotoRepository` und `PhotoJson` (Ordner `photo-data/`); unbekannte `formatVersion` wird nicht übersprungen; Test für eine unterbrochene Migration; Integrationstest mit alter Beispieldatei und Bildkopien (6.2).
- Ergänzen: ARCHITECTURE.md Abschnitt 2 und Reihenfolge beim Hinzufügen in 6.1 (ADR-005).
- Ergänzen: Migration vor `CleanUpCopiesUseCase` in `Main` (seit #55 Composition Root); `CleanUpCopiesUseCase` entfernt verwaiste Dateien unter `photo-data/` (A-17); Entwurfsfrage P-04.

**#88 B6-10 Oberfläche**
- Die Aktionen nennen: Tags zuweisen und entfernen, nach Tag filtern (Auswahl aus den Tags des Albums, „Alle“, Trefferzahl), Foto in weiteres Album aufnehmen. Keine Ansicht für Fotos ohne Album (A-17).
- Ergänzen: Meldungen nur aus `Result` über `reason().message()`, drei Zweige ok / warning / error.
- Ergänzen: Protokoll für das manuelle Durchklicken mit den AK-IDs aus 3.4.
- Ergänzen: Messung NFA-01 nach A-14 wiederholen (#73, R-09).

### 6.7 Offene Entwurfsfragen an das Team

Fragen an das Team, nicht an den Auftraggeber; weder in ARCHITECTURE.md noch in ADR-005 festgelegt.

| ID | Frage | betroffene Klassen | betroffene Tests |
|---|---|---|---|
| P-01 | Welche Signatur hat `Album.addPhoto`, wenn `Album` nur Verweise hält (weiter `Photo` oder `PhotoId` und `ContentHash`)? | `Album`, `AddPhotoUseCase`, `AddPhotoToAlbumUseCase` | `AlbumTest` (6 Tests, 6.1), `TestPhotos.albumWith`, `FileAlbumRepositoryTest#saveOverwritesPreviousState` |
| P-02 | Bekommt `Photo.restore` einen Parameter für Tags? **Entschieden:** ja, als zusätzliche Variante mit Tags, die dieselben Tag-Regeln prüft wie das Zuweisen; die bisherige Variante ohne Tags bleibt (so umgesetzt in #169). | `Photo`, `PhotoJson`, `InMemoryPhotoRepository` | `PhotoTest#restoreChecksTagRules` (neu); die drei bisherigen `PhotoTest`-Tests bleiben grün (6.1) |
| P-03 | Behält `DescribePhotoUseCase.execute` die `albumId`, obwohl Titel und Beschreibung am Foto geändert werden? | `DescribePhotoUseCase`, `PhotoDescriptionDialog` | `DescribePhotoUseCaseTest#unknownAlbum` und übrige Aufrufe |
| P-04 | Name und Schicht der Klasse für die Migration (in 5.2 nicht genannt) | `Main`, `FileAlbumRepository`, neue Klasse | Test der Migration, Integrationstest (6.2) |

### 6.8 Rückblick (#92)

Die Stunden sind rückblickende Näherungswerte aus unserer Zusammenarbeit, keine gemessenen oder personengenau aufgeschlüsselten Team-Stunden. Die Schätzung pro Teil ist ebenfalls rückblickend angesetzt.

| Teil | Geschätzt (h) | Tatsächlich, grob geschätzt (h) |
|---|---:|---:|
| #86 a | 1 | 0,5 |
| #86 b1 | 1 | 0,5 |
| #86 b2 | 1 | 0,5 |
| #87 | 1 | 0,5 |
| #88 | 1 | 0,25 |
| Doku aus 5.5 | 1 | 1 |
| **Summe für die geschätzten Teile** | **6** | **3,25** |
| #89 Regressionstests | keine Schätzung in 6.4 | 0,5 |
| **Summe einschließlich #89** | **keine Schätzung für #89** | **3,75** |

Verglichen mit der rückblickenden Schätzung von 6 Stunden liegt der grob geschätzte Ist-Aufwand bei 3,25 Stunden für die geschätzten Teile; inklusive #89 sind es 3,75 Stunden, für das keine Schätzung vorliegt. Überraschend war, dass für #88 trotz abgeschlossener Abhängigkeit #86 der benötigte Use Case zum Aufnehmen eines Fotos in ein weiteres Album noch ergänzt werden musste. Im Review fiel außerdem auf, dass ein Filter-Refresh eine Warnmeldung verdecken konnte. Daraus nehmen wir mit, Abhängigkeiten anhand der tatsächlich benötigten Funktionen zu prüfen und Meldungen nach UI-Aktualisierungen gezielt zu testen.
