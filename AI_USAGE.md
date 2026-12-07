# AI_USAGE.md · Photo Album

Dokumentation unseres KI-Einsatzes nach Projektbeschreibung, Abschnitt 13.

## Übersicht und Abschluss-Check (B7-05, #99)

| Fall | Block | Werkzeug/Modell | Prompt | Begründet verworfen |
|---|---|---|---|---|
| 1 | 2 | Claude Opus 5.5 (claude.ai) | [`grill-me.md`](prompts/grill-me.md) | 4 Vorschläge (Tabelle in Fall 1) |
| 2 | 3 | Claude Opus 5.5 (claude.ai) | [`class-diagram-review.md`](prompts/class-diagram-review.md) | Vorschläge 4 und 5 |
| 3 | 4 | Claude Code in VS Code, Claude Opus 5.5 | [`ui-albenuebersicht-plan.md`](prompts/ui-albenuebersicht-plan.md) | README-Änderung, gehört nicht zum Issue |
| 4 | 5 | GitHub Copilot, Modell Auto | [`ak-test-generation.md`](prompts/ak-test-generation.md) | zu schwacher Test für AK-02.8 |
| 5 | 6 | Claude Code im Web, Claude Opus 5.5 | [`cr-umsetzung-86.md`](prompts/cr-umsetzung-86.md) | ein einziger Umbau-PR für #86 b und #87 b |
| 6 | 6 | GitHub Copilot, Modell Auto | [`block6-cr-ui.md`](prompts/block6-cr-ui.md) | nichts verworfen; Review-Fund behoben |

Geprüft zur Abgabe: 6 Fälle, jeder mit Aufgabe/Ziel, Werkzeug/Modell, Ergebnis, kritischer Bewertung und Entscheidung; in 5 Fällen wurde etwas begründet verworfen (gefordert: mindestens 3 Fälle, mindestens 1 verworfen). Jeder Prompt liegt unter `prompts/` und steht in `config/ai.yml`.

## Fall 1 · Block 2 · „Grill me“ zur REQUIREMENTS.md

| Feld | Inhalt |
|---|---|
| Aufgabe/Ziel | REQUIREMENTS.md v1 von einer KI als kritischem Auftraggeber prüfen lassen: Lücken, Widersprüche, fehlende Grenzfälle und unklare Begriffe finden (Block 2, Folie 36). |
| Werkzeug/Modell | Claude Opus 5.5 (claude.ai) · Prompt: [`prompts/grill-me.md`](prompts/grill-me.md). Als Kontext durfte die KI nur `REQUIREMENTS.md` und die Projektbeschreibung verwenden. |
| Ergebnis | 8 Fragen, die wir selbst beantwortet haben, danach die 5 wichtigsten offenen Punkte als Tabelle (Zusammenfassung unten). |
| Kritische Bewertung | Die meisten Punkte waren berechtigt: Vieles hatten wir entschieden, aber nicht aufgeschrieben (Ablageort, Prüfreihenfolge, selbst festgelegte Zahlen), und zwei Anforderungen widersprachen sich im Fehlerfall (NFA-02, NFA-04). Nicht übernommen haben wir Vorschläge, die einen Stakeholder umformulieren, Messdetails in eine Anforderung ziehen oder eine bereits getroffene Annahme wieder zur Frage machen würden – erkannt durch Abgleich mit der Projektbeschreibung, Folie 25 und unseren Annahmen. |
| Entscheidung | Die meisten Vorschläge übernommen oder angepasst, 4 begründet verworfen (Tabelle unten). |

### Offene Punkte der KI und unsere Entscheidung

| Thema | Problem laut KI | Entscheidung | Begründung |
|---|---|---|---|
| Löschen im Fehlerfall | Scheitert das Löschen eines Albums mittendrin, widersprechen sich NFA-02 (Stand wie vorher) und NFA-04 (keine Bilddaten mehr). | übernommen: NFA-02 nimmt bestätigtes Löschen aus | Ein bestätigtes Löschen wird zu Ende geführt, nicht zurückgedreht. |
| | | angepasst: NFA-04 ergänzt um „klappt das Löschen einer Datei nicht, wird sie spätestens beim nächsten Start entfernt“ | Der Normalfall „direkt nach Abschluss“ bleibt; die Ausnahme gilt nur für den Fehlerfall. |
| | | übernommen: AK für gescheitertes Hinzufügen (UC-05 6a) und gescheitertes Löschen | FA-09 und FA-10 hatten keinen Fehlerfall. |
| | S4 („wirklich verschwinden“) passe nicht zur Messgröße von NFA-04. | verworfen: S4 umformulieren | Die Stakeholder-Tabelle gibt den Bedarf in den Worten des Stakeholders wieder; präzisiert wird er in NFA-04. |
| | Abgrenzung von „gelöscht“ (Papierkorb, Wiederherstellung, Überschreiben) als Annahme eintragen. | verworfen | NFA-04 legt fest, was weg sein muss: keine Bilddaten in der Datenhaltung der App. Was außerhalb der App mit dem Datenträger möglich ist, liegt außerhalb der Systemgrenze. |
| Annahmen | Selbst festgelegte Werte (3 s, 4 von 5 Testpersonen, 60 s) stehen in keiner Annahme. | übernommen: als Annahmen in 3.2 | Sonst sieht es so aus, als kämen die Werte vom Auftraggeber. |
| KS-01 | „Dienst außerhalb der App“ meint nur von der App ausgelöste Übertragungen, steht aber nicht im Text. Liegt die Ablage in einem synchronisierten Ordner (z. B. OneDrive), verlassen Fotos trotzdem das Gerät. Der Messweg prüft nur TCP. | übernommen: „von der App ausgelöst“ in KS-01 · Ablage in einem lokalen, nicht synchronisierten Ordner als Annahme und im Given von AK-KS-01.1 · Messweg auf allen Netzwerkverkehr der App | Echte Lücke, die wir übersehen hatten. |
| NFA-01 | Ohne Fotogröße ist die Ladezeit mit beliebig kleinen Bildern erfüllbar; Quelle der 3 s fehlt. | übernommen: 3 s als Annahme · angepasst: Größenordnung der Testfotos als Annahme in der Bedingung | Bedingung muss die Prüfung festlegen; der Wert ist unser eigener. |
| | Referenz-Laptop in die NFA aufnehmen. | verworfen | Die Beispiel-NFA auf Folie 25 nennt das Gerät auch nicht; Gerät und Messverfahren gehören in TESTING.md. |
| Dateityp und Prüfreihenfolge | UC-05 („ob es ein Bild ist“) widerspricht FA-02 („nur JPEG oder PNG“). Bei mehreren Fehlern ist offen, welche Meldung kommt. | übernommen: UC-05 an FA-02 angleichen · Reihenfolge lesbar → Format → Größe → doppelt → Album voll, nur der erste Fehler wird gemeldet · AK für ein GIF und für eine Datei mit mehreren Fehlern | Echter Widerspruch; Reihenfolge stand bisher nur im Testentwurf. |
| | HEIC-Fotos (iPhone) dem Auftraggeber vorlegen. | verworfen | Nach A-03 sind nur JPEG und PNG erlaubt. iPhones können Fotos als JPEG speichern und wandeln sie beim Übertragen auf einen PC um. |
| Doppelte Albumnamen | Für Umbenennen in den eigenen Namen, Groß-/Kleinschreibung und „Urlaub 1 1“ fehlen AK. | übernommen | Die Regel ist sonst nicht prüfbar. |
| NFA-05 | Zielgruppe und „leere Albenübersicht“ stehen nicht in der Bedingung. | übernommen | Beides gehört zur Messbedingung. |

## Fall 2 · Block 3 · Klassendiagramm-Review

| Feld | Inhalt |
|---|---|
| Aufgabe/Ziel | Das Klassendiagramm von einer KI prüfen lassen, mit den drei Prüfungen aus Block 3, Folie 40: Regel-Check, Konsistenz-Check, Kopplungs-Check (Block 3, Folie 42). |
| Werkzeug/Modell | Claude Opus 5.5 (claude.ai) · Prompt: [`prompts/class-diagram-review.md`](prompts/class-diagram-review.md). Als Kontext durfte die KI nur `ARCHITECTURE.md`, `klassendiagramm.svg` und die beiden Sequenzdiagramme verwenden (Stand `main` nach #123). |
| Ergebnis | Alle Geschäftsregeln liegen in `Album` oder `Photo`, keine in der Oberfläche; jede Nachricht der Sequenzdiagramme hat eine Operation im Klassendiagramm. Dazu 5 Vorschläge (Tabelle unten). |
| Kritische Bewertung | Die Befunde waren nachprüfbar und bezogen sich nur auf unsere Dateien; erfundene Klassen oder Zahlen gab es nicht. Die genannte Zahl der Abhängigkeiten stimmt mit den Pfeilen im Diagramm überein. Vorschlag 4 übersieht, dass wir die Kopplung von `AddPhotoUseCase` in Abschnitt 4 schon begründet und eine Factory in Abschnitt 7 verworfen haben – erkannt durch Abgleich mit ARCHITECTURE.md. Einschränkung: Das Review lief nicht in einer frischen Sitzung, sondern in der, in der Claude beim Abschnitt 11 (KI-Komponente) mitgeholfen hat; Vorschlag 5 betrifft genau diesen Teil. Beim Kopplungs-Check nannte die KI im Befund zwar `AddPhotoUseCase` und `SuggestDescriptionUseCase` mit je 5 Abhängigkeiten, ihr Vorschlag 4 bezieht sich aber nur auf `AddPhotoUseCase` und erklärt nicht, warum der gleich stark gekoppelte `SuggestDescriptionUseCase` nicht betroffen sein soll – erkannt durch Nachzählen der Pfeile im Diagramm. |
| Entscheidung | Vorschläge 1, 2 und 3 übernommen, Vorschläge 4 und 5 begründet verworfen. |

### Vorschläge der KI und unsere Entscheidung

| Nr. | Check | Vorschlag der KI | Entscheidung | Begründung |
|---|---|---|---|---|
| 1 | Konsistenz | `Result` mit `ok`, `warning(Grund)`, `error(Grund)` als Klasse in `application` einzeichnen; alle `execute`-Methoden geben `Result` zurück, der Typ fehlt aber im Diagramm. | übernommen | Das `Result` ist unsere zentrale Entscheidung zur Fehlerbehandlung (ADR-003); ohne die Klasse ist im Diagramm nicht zu sehen, was die Oberfläche zurückbekommt. Mit #40 eingezeichnet. |
| 2 | Konsistenz | Operation und Use Case für den Abgleich der Kopien beim Start ergänzen (ADR-002). | übernommen | War schon als Schwäche notiert (ARCHITECTURE.md, Abschnitt 10); jetzt als `deleteCopiesExcept` und `CleanUpCopiesUseCase` im Klassendiagramm. |
| 3 | Regel | Alle Grenzwerte als Konstanten in `Album` und `Photo` zeigen, nicht nur `MAX_DESCRIPTION_LENGTH`. | übernommen | Zeigt NFA-03 (jeder Grenzwert an genau einer Stelle) direkt im Klassendiagramm. |
| 4 | Kopplung | Erzeugen und Prüfen des `Photo` aus `AddPhotoUseCase` in eine eigene Klasse (z. B. `PhotoFactory`) auslagern, weil der Use Case 5 Abhängigkeiten hat. | verworfen | `AddPhotoUseCase` koordiniert nur; jede Prüfung liegt schon in `Photo` und `Album`, jede Speicherung hinter einem Port (ARCHITECTURE.md, Abschnitt 4). Eine eigene Klasse brächte eine Klasse mehr, ohne eine Regel zu verlagern; eine Factory haben wir in Abschnitt 7 und ADR-001 bewusst verworfen. |
| 5 | Konsistenz | In Abschnitt 2 den Port `DescriptionSuggester` (nur Entwurf) ergänzen und `SuggestDescriptionUseCase` bei `PhotoStorage` nennen. | verworfen | Abschnitt 2 beschreibt die Ports, die gebaut werden. Die KI-Komponente ist nur entworfen (Won't) und steht vollständig in Abschnitt 11 und im Klassendiagramm; eine Zeile in Abschnitt 2 würde einen Port neben die gebauten stellen, den es im Code nicht geben wird. |

## Fall 3 · Block 4 · Claude Code bei der Albenübersicht (#53)

| Feld | Inhalt |
|---|---|
| Aufgabe/Ziel | Die JavaFX-Albenübersicht (#53, FA-06, FA-08, FA-09, NFA-05) mit einem Coding Agent umsetzen: erst einen Plan erstellen lassen (Klassen in `ui`, Aufruf der Use Cases, Anzeige von `ok`/`warning`/`error`, abgedeckte AK), dann programmieren. |
| Werkzeug/Modell | Claude Code in VS Code, Modell Claude Opus 5.5 · Prompt: [`prompts/ui-albenuebersicht-plan.md`](prompts/ui-albenuebersicht-plan.md). Plan und Ergebnis wurden zusätzlich in einem zweiten Claude-Chat gegengeprüft. Umgesetzt von Emily Hägele, dokumentiert von Iven Müller. |
| Ergebnis | Ein Plan für die Albenübersicht mit Klassen, Use-Case-Aufrufen und Fehlerbehandlung, danach die Umsetzung von #53. |
| Kritische Bewertung | Die KI hat den `error`-Fall beim Löschen eines Albums (Album bleibt erhalten, Meldung wird angezeigt) mit NFA-02 begründet. Wir haben das zuerst für falsch gehalten, weil NFA-02 ein bestätigtes Löschen ausnimmt. Bei der Prüfung im Review hat sich gezeigt, dass die Begründung stimmt: Scheitert schon das Löschen der Albumdatei, ist noch nichts gelöscht, und es gilt die Grundregel von NFA-02; die Ausnahme greift erst, wenn ein Löschen zu Ende geführt wird. So steht es auch im Code (`DeleteAlbumUseCase`, Test „NFA-02: Albumdatei lässt sich nicht löschen …“). Außerdem wollte die KI nebenbei die README ändern, obwohl das nicht zu #53 gehört. Gut war, dass die KI selbst gemeldet hat, dass die vorläufige Verdrahtung in `PhotoAlbumApp` gegen ARCHITECTURE.md, Abschnitt 1 (Composition Root) verstößt, statt es stillschweigend umzusetzen (siehe #142, Abweichungen). |
| Entscheidung | README-Änderung verworfen, weil sie nicht zum Issue gehört (ein Issue, ein PR) · Begründung mit NFA-02 nach Prüfung beibehalten · der übrige Plan war Grundlage für die Umsetzung von #53. |

## Fall 4 · Block 5 · Testfälle aus Akzeptanzkriterien (#76)

| Feld | Inhalt |
|---|---|
| Aufgabe/Ziel | Aus ausgewählten Akzeptanzkriterien und Geschäftsregeln belastbare JUnit-Tests für Domäne und Use Cases ableiten, einschließlich Normal-, Fehler- und Grenzfällen. |
| Werkzeug/Modell | GitHub Copilot (Coding-Agent-Unterstützung); Modell Auto-Auswahl, das konkrete Modell wurde nicht ausgewiesen. Prompt: [`prompts/ak-test-generation.md`](prompts/ak-test-generation.md), versionierte Zusammenfassung der Arbeitsanweisung, kein wörtliches Chatprotokoll. Als Kontext dienten `REQUIREMENTS.md`, die Domänen-/Use-Case-Klassen und die zugehörigen Tests. |
| Ergebnis | Ergänzt wurden Tests für Albumname-Grenzen, Fototext-Grenzen, doppelte Albumnamen, persistente Duplikaterkennung nach Neustart, selektives Löschen von Bildkopien und Dateieingabe-Prüfungen mit den realen Adaptern. Die Zuordnung steht in `TESTING.md`, Abschnitt 3. |
| Kritische Bewertung | Jeder Test wurde gegen die AK-ID und den betroffenen Vertrag geprüft. Fehlerfälle prüfen zusätzlich den `Result`/die Exception, den unveränderten Albumzustand und – soweit betroffen – das Fehlen einer Bildkopie. Die leere 0-Byte-Datei wurde nicht als ungeprüfter Zusatzvorschlag behandelt: #72 und AK-02.2 verlangen ihre Ablehnung; der Test dafür ist ergänzt. `.jpg` mit PNG-Inhalt, `../` und Steuerzeichen wurden dagegen nicht als Anforderungen angenommen. |
| Verworfenes Beispiel | Ein naheliegender Test für AK-02.8 prüft nur `assertFalse(result.isOk())`. Er wurde verworfen: Auch eine Meldung „Datei zu groß“ würde ihn bestehen lassen, obwohl A-13 bei einer 60-MB-PDF zuerst das Format beanstandet. `AddPhotoUseCaseTest.reportsFormatBeforeSize` prüft stattdessen `Reason.FORMAT_NOT_SUPPORTED` und den unveränderten Albumstand. |
| Entscheidung | Die Tests benennen die AK-ID und prüfen die fachlich entscheidende Ausgabe. Die verworfene Variante bleibt als Beispiel für eine zu schwache Assertion dokumentiert. #75 und #76 werden gemeinsam bearbeitet, weil das Evaluation Set die Testfälle für das spätere KI-Feature spezifiziert und Fall 4 die Herkunft und menschliche Prüfung der KI-unterstützten Testarbeit dokumentiert; beides sind zusammengehörige Block-5-Testdokumentation, keine Produktionsänderung. |

## Fall 5 · Block 6 · Claude bei der Umsetzung des Change Request (#86, #91)

| Feld | Inhalt |
|---|---|
| Aufgabe/Ziel | Den Change Request CR-1 auf Basis der Impact Analysis (CHANGE_REQUEST.md) umsetzen: zuerst Tags am Foto (#86 a), dann den Port `PhotoRepository` und den Umbau nach ADR-005 in zwei Schritten (#86 b1 und b2). Die KI sollte dabei auch prüfen, ob die Vorschläge der Impact Analysis (Klassennamen, Aufteilung, Reihenfolge) im Code so funktionieren. |
| Werkzeug/Modell | Claude Opus 5.5 in Claude Code im Web (claude.ai/code); läuft in der Cloud, Zugriff auf das GitHub-Repository über den Browser und auf Emilys Projektordner über die Desktop-App, gepusht hat Emily per Skript · Prompt: [`prompts/cr-umsetzung-86.md`](prompts/cr-umsetzung-86.md), versionierte Zusammenfassung der Arbeitsanweisungen, kein wörtliches Chatprotokoll. Kontext: CHANGE_REQUEST.md, ADR-005, AGENTS.md, der Code auf `main`. |
| Ergebnis | #169 (`PhotoTag`, Tags am `Photo`), #179 (Use Cases zum Taggen), #171 (Port `PhotoRepository`, `InMemoryPhotoRepository`, Vertragstest), #182 (b1: Refactoring ohne Verhaltensänderung), #183 (b2: Album hält Verweise, Use Cases nach A-17 und A-18); alle gemergt. Die KI hat zwei Stellen in der Impact Analysis gefunden, die im Code nicht passten: der vorgeschlagene Klassenname `Tag` kollidiert mit JUnits `@Tag`, das alle Tests importieren; und die erste Fassung von #86 a lag über der 400-Zeilen-Grenze. |
| Kritische Bewertung | Übernommen: Umbenennung in `PhotoTag` (im PR begründet) und Teilung von #86 a in #169 und #179. Korrigiert durch Reviews: Die KI hatte im Port `findAll()` für die Duplikatsuche und den Abgleich beim Start vorgesehen; Steven hat im Review zu #171 gezeigt, dass das bei jedem Hinzufügen alle Fotodateien liest (NFA-01) und bei einer defekten Datei Daten löschen kann (R-02). Ersetzt durch `findByHash` und `deleteAllExcept`. Die offenen Fragen F-05/F-06 hat die KI zunächst selbst im Code entschieden; das widerspricht AGENTS.md (Verbot 2), aufgefallen in Ivens Review zu #169, und wurde erst durch die Teamentscheidung A-19 gedeckt. Übersehen hat die KI zwei Fehler, die erst im Review auffielen: #182 hatte beim Kopieren den Test für #172 aus #178 gelöscht (gegen AGENTS.md, wiederhergestellt in 9ae9bb3); #183 schrieb Albumdateien Version 1 ohne Migration beim nächsten Speichern ohne Titel und Beschreibungen zurück (#186, behoben in #187). |
| Verworfenes Beispiel | Die KI hat für #86 b zuerst einen einzigen Umbau-PR zusammen mit #87 b vorgeschlagen, mit der Begründung, ein Schnitt je Use Case lasse `main` zwischendurch kaputt. Verworfen: Das Team hat in CHANGE_REQUEST.md 6.5 entschieden, #86 b in ein Refactoring ohne Verhaltensänderung (b1) und die fachliche Änderung (b2) zu teilen, damit Struktur und Verhalten nicht gleichzeitig geändert werden (R-05, Folie 10). Die Teilung war richtig. Beim Umfang von b2 lag die KI aber richtig: #183 hatte trotz Teilung rund 1.250 geänderte Zeilen, weil die Umstellung des Albums alle Tests auf einmal betrifft. |
| Entscheidung | Code der KI nur nach Review durch eine andere Person; Abweichungen von der Impact Analysis stehen im PR unter „Abweichungen“. Entscheidungen, die nicht in REQUIREMENTS.md, CHANGE_REQUEST.md oder einem ADR stehen, gehen als Frage ans Team (A-22; P-05 vorgeschlagen, noch nicht in CHANGE_REQUEST.md) statt in den Code. Die Aufteilung von #86 b folgt 6.5, nicht dem ersten Vorschlag der KI. |

## Fall 6 · Block 6 · Change Request in der UI (#88)

| Feld | Inhalt |
|---|---|
| Aufgabe/Ziel | CR-1 in der JavaFX-Oberfläche bedienbar machen: Foto in ein weiteres Album aufnehmen, Tags zuweisen und entfernen sowie Fotos nach Tag filtern. |
| Werkzeug/Modell | GitHub Copilot; Modell Auto-Auswahl, das konkrete Modell wurde nicht ausgewiesen. Prompt: [`prompts/block6-cr-ui.md`](prompts/block6-cr-ui.md). Als Kontext dienten `CHANGE_REQUEST.md`, `AGENTS.md` und die vorhandenen UI-, Use-Case- und Testklassen. |
| Ergebnis | Ergänzt wurden die UI-Aktionen, Filterauswahl und Trefferzahl sowie die Composition-Root-Verdrahtung. Da der auf `main` erwartete UC-08-Use-Case fehlte, wurde er samt Tests ergänzt; `ShowAlbumUseCase` erhielt außerdem die Tagfilter-Abfrage. Die Album-Löschbestätigung erklärt jetzt, dass gemeinsam genutzte Fotos erhalten bleiben. |
| Manuelles Prüfprotokoll | Laut P5 manuell durchgeklickt und bestanden: AK-11.1–11.5; AK-13.1–13.15; AK-14.1–14.4; AK-15.1–15.6. AK-10.3 war ebenfalls Teil der vorigen manuellen Prüfung; die Warnung verschwand dabei jedoch unbemerkt, was im Review auffiel. Den konkreten Warnungspfad nach dem Fix bitte erneut manuell bestätigen. |
| Kritische Bewertung | Build und 279 automatisierte Tests liefen mit Java 21 erfolgreich. Das Review fand einen UI-Fehler, durch den Warnungen nach erfolgreicher Aktualisierung der Filteransicht verschwanden; der Ablauf wurde so geändert, dass eine erfolgreiche Filterung Meldungen nicht mehr überschreibt. Die Anzeige dieser Warnung muss nach dem Fix noch manuell bestätigt werden. |
| Entscheidung | Übernommen nach Review: UI-Aktionen, Filter mit Trefferzahl und der fehlende Use Case UC-08 samt Tests; der Fehler mit verschwindenden Warnungen wurde vor dem Merge behoben. Offen bleibt die manuelle Bestätigung des Warnungspfads. Als Fall 6 nummeriert, weil Fall 5 schon für #91 vergeben war (#180). |
