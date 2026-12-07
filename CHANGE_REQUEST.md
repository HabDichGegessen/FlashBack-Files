# CHANGE_REQUEST.md · Photo Album

Impact Analysis zum Change Request CR-1 (Software Engineering II.1, Block 6). Dieser Teil (#82) nennt die betroffenen und neuen Anforderungen und Akzeptanzkriterien. Architektur, Datenmodell und ADRs stehen in Abschnitt 5 (#83), Tests, Risiken und Aufwand in #84. Alle IDs beziehen sich auf [REQUIREMENTS.md](REQUIREMENTS.md); dort ist noch nichts geändert.

## 1. Mini-Impact-Analysis (Folie 12)

### 1.1 Welche Anforderung widerspricht CR-1?

- **A-07** („eigene Kopie der Bilddatei je Album“) widerspricht CR-1.1 („Die Datei wird dabei nur einmal gespeichert.“).
- Daraus folgen Widersprüche zu CR-1.2: **AE-03** und **FA-09** löschen beim Löschen eines Albums die enthaltenen Fotos mit. Ein Foto, das auch in einem anderen Album liegt, darf dabei aber nicht verändert werden.

### 1.2 Welche Klasse ändert sich am stärksten?

- **`Album`** (Domäne). Heute besitzt es seine Fotos als Komposition (`List<Photo>`, „Album löschen löscht seine Fotos mit“). Künftig hält es nur noch Verweise auf Fotos (`PhotoId` und `ContentHash`, den Hash für die Duplikatregel je Album), weil ein Foto in mehreren Alben liegt (CR-1.1).
- Dadurch ändern sich `restore`, `photos()` und `removePhoto` (gibt einen Verweis zurück); `describePhoto` entfällt, Titel und Beschreibung ändert man am Foto. Einzelheiten in Abschnitt 5.

### 1.3 Welcher bestehende Test wird nach der Änderung rot?

folgt in #84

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

Die Namen sind ein Vorschlag.

| Klasse | Schicht | Aufgabe | Quelle | hängt ab von |
|---|---|---|---|---|
| `Tag` | Domäne | Wertobjekt: 1–20 Zeichen, Konstante `MAX_LENGTH`; Vergleich ohne Unterschied bei Groß-/Kleinschreibung | CR-1.3 · FA-13 · NFA-03 · A-19 | – |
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
| ARCHITECTURE.md, Abschnitt 1 | Komponentenübersicht: Anzahl Use Cases und Ports, Domäne um `Tag`, Entwurfsziel NFA-04 („eigene Kopie je Album“) |
| ARCHITECTURE.md, Abschnitt 2 | Ports und Adapter (`PhotoRepository`, `PhotoStorage` ohne A-07), Datenablage und JSON-Beispiel, Begründung der Bildkopien (ADR-002, A-07) |
| ARCHITECTURE.md, Abschnitt 3 | Regel „Album löschen löscht seine Fotos mit“ (AE-03, Komposition); neue Tag-Regeln |
| ARCHITECTURE.md, Abschnitt 5 | Klassendiagramm-Tabelle: `Album 1 ◆— 0..100 Photo`, `Album.describePhoto`, `PhotoStorage` (A-07) |
| ARCHITECTURE.md, Abschnitte 6.1 und 6.2 | Reihenfolge beim Hinzufügen (drei Dateien), Ablauf „Album löschen“ (A-17) |
| ARCHITECTURE.md, Abschnitte 8, 9, 10 | ADR-Tabelle, Konsistenzprüfung zu ADR-002, Schwäche „jedes Foto liegt mindestens doppelt“ |
| `docs/design/klassendiagramm.svg`, `crc-karten.svg`, `komponentenuebersicht.svg` | `Album`, `Photo`, neue Klassen und Port |
| `docs/design/sequenz-foto-hinzufuegen.svg`, `sequenz-album-loeschen.svg` | Abläufe wie in ARCHITECTURE.md 6.1 und 6.2 |
| AGENTS.md | Abgleich beim Start (ADR-002), Konstante für Tags |

### 5.6 Folgen der Teamentscheidungen

Die Punkte, die CR-1 offen lässt, hat das Team in Abschnitt 4 festgelegt (A-17 bis A-21). Für die Architektur folgt daraus:

| ID | betroffene Klassen | Folge |
|---|---|---|
| A-17 | `RemovePhotoUseCase`, `DeleteAlbumUseCase`, `CleanUpCopiesUseCase` | Ein Foto ohne Album wird mit Fotodatei und Bildkopie gelöscht; `DeletePhotoPermanentlyUseCase` und eine Ansicht für Fotos ohne Album entfallen. Der Abgleich beim Start entfernt verwaiste Dateien unter `photo-data/` und `photos/` |
| A-18 | `AddPhotoUseCase`, `PhotoRepository` | gleicher Inhalt: vorhandenes Foto aufnehmen, Suche nach Hash im `PhotoRepository`; bei mehreren Treffern nach der Migration das Foto mit der kleinsten `PhotoId` |
| A-19 | `Tag` | Leerzeichen am Rand entfernen, ein Emoji zählt als ein Zeichen (wie `AlbumName`, `Characters`) |
| A-20, A-21 | `Tag`, `ShowAlbumUseCase` bzw. Filter-Use-Case, `AlbumView` | Vergleich ohne Groß-/Kleinschreibung; Auswahl aus den Tags des Albums, „Alle“ hebt den Filter auf |
