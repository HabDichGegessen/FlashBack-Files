# CHANGE_REQUEST.md · Photo Album

Impact Analysis zum Change Request CR-1 (Software Engineering II.1, Block 6). Dieser Teil (#82) nennt die betroffenen und neuen Anforderungen und Akzeptanzkriterien. Architektur, Datenmodell und ADRs folgen in #83, Tests, Risiken und Aufwand in #84. Alle IDs beziehen sich auf [REQUIREMENTS.md](REQUIREMENTS.md); dort ist noch nichts geändert.

## 1. Mini-Impact-Analysis (Folie 12)

### 1.1 Welche Anforderung widerspricht CR-1?

- **A-07** („eigene Kopie der Bilddatei je Album“) widerspricht CR-1.1 („Die Datei wird dabei nur einmal gespeichert.“).
- Daraus folgen Widersprüche zu CR-1.2: **AE-03** und **FA-09** löschen beim Löschen eines Albums die enthaltenen Fotos mit. Ein Foto, das auch in einem anderen Album liegt, darf dabei aber nicht verändert werden.

### 1.2 Welche Klasse ändert sich am stärksten?

folgt in #83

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
