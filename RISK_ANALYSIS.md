# RISK_ANALYSIS.md · Photo Album

Release- und Risikoanalyse zum Abschluss (Software Engineering II.1, Block 7, Projektbeschreibung Abschnitt 14). Dieser Teil (#95) enthält die Risiken, die Risikomatrix und die Maßnahmen, Abschnitt 4 die Quality Gates (#96), Abschnitt 5 und 6 Rollout-Plan und KI-Governance (#97), Abschnitt 7 die Release-Entscheidung (#98).

Stand: `main` am 07.12.2026 abends, nach dem Merge der Impact Analysis (#149, #150, #156), der Umsetzung des Change Request (#169, #171, #179, #181 bis #185) und der Fehlerbehebungen #178 und #187.

Die Risiken heißen RA-01 bis RA-09, damit sie nicht mit R-01 bis R-10 aus CHANGE_REQUEST.md verwechselt werden.

## 1. Risiken

**Skalen.** Wahrscheinlichkeit: *niedrig* (nur bei einer seltenen Verkettung von Umständen), *mittel* (kann im normalen Betrieb oder Projektverlauf vorkommen), *hoch* (ist ohne Gegenmaßnahme zu erwarten). Auswirkung: *niedrig* (lästig, ohne Folgen für Daten oder Abgabe), *mittel* (eine Funktion oder ein Artefakt ist beeinträchtigt, lässt sich aber beheben), *hoch* (Daten der Nutzer:in gehen verloren oder ein Pflichtartefakt fehlt bei der Abgabe).

Die Bewertung gilt für den heutigen Stand, also nach den Maßnahmen, die schon umgesetzt sind.

| ID | Art | Risiko | Wahrscheinlichkeit | Auswirkung | Begründung |
|---|---|---|---|---|---|
| RA-01 | Produkt | **Datenverlust beim Start durch eine defekte Datei:** Der Abgleich beim Start hält Bildkopien für übrig, deren Album- oder Fotodatei nicht gelesen werden kann, und löscht sie (#172, CHANGE_REQUEST.md R-02). | niedrig | hoch | Für Albumdateien behoben mit #178. Für Fotodateien ebenfalls abgesichert: `FilePhotoRepository.deleteAllExcept` liest keine Fotodatei (#181, Test `deleteAllExceptKeepsBrokenFileOfKeptPhoto`), und das Löschen nach A-17 prüft vorher, ob alle Albumdateien lesbar sind (#183, Tests in #184). Ein Restrisiko bleibt nur für Fehlerfälle, die kein Test abdeckt; passiert es, sind die Bildkopien unwiderruflich weg. |
| RA-02 | Produkt | **Datenverlust bei der Migration auf CR-1:** Mit CR-1 ändert sich das Dateiformat (`formatVersion` 2, ADR-005). Läuft der Abgleich vor oder ohne vollständige Migration, hält er Kopien migrierter Fotos für übrig (CHANGE_REQUEST.md R-01, R-08). | niedrig | hoch | Die Maßnahme ist umgesetzt: Die Migration läuft in `Main` vor dem Abgleich, und abgeglichen wird nur nach fehlerfreier Migration (Test `migrationBeforeCleanUpKeepsEverything`). Jede Nutzer:in mit Daten aus v1.0.0 durchläuft die Migration aber genau einmal; ein übersehener Fall träfe alle. |
| RA-03 | Produkt | **Fehler in der Oberfläche bleiben unentdeckt:** `ui` hat 0 % Coverage (TESTING.md 10.1), der Usability-Test für NFA-05 steht noch aus (#74). Mit CR-1 kamen Tags, Filter und „Foto in weiteres Album“ dazu (#185). | niedrig | mittel | Die neuen Abläufe aus #185 sind manuell durchgeklickt; offen ist nur die Warnung bei AK-10.3. Die Regeln liegen in der getesteten Domäne, deshalb ist die Auswirkung begrenzt. |
| RA-04 | Projekt | **Change Request bis zur Abgabe nicht fertig:** Die Impact Analysis schätzte rund 50 Stunden (CHANGE_REQUEST.md 6.4, R-10); verbindliche Abgabe ist der Tag `final`. | mittel | hoch | Domäne, Use Cases, Dateiformat, Migration und Oberfläche sind gemergt (#179, #181 bis #185). Offen sind vor allem Doku (#90), Release v1.1.0 (#93) und die Abschlussartefakte aus Block 7. Fehlt etwas davon, fehlen Punkte für „Change Request analysiert und umgesetzt“ (Projektbeschreibung 16.1). |
| RA-05 | Projekt | **Ausfall einer Person vor der Präsentation:** Jemand wird krank oder ist verhindert. | mittel | mittel | Fünf Personen im Dezember; die Präsentation zählt 30 % der Note (Projektbeschreibung 16). Die anderen können übernehmen, wenn sie den Teil kennen. |
| RA-06 | Projekt | **Fehler aus KI-Ergebnissen gelangen in die Abgabe:** Viele PRs tragen das Label `ai-assisted`; eine KI-Ausgabe kann plausibel klingen und trotzdem falsch sein. | mittel | mittel | Mehrfach im eigenen Projekt belegt, jeweils im Review gefunden: In AI_USAGE.md Fall 3 wurde eine Begründung zuerst falsch beurteilt und erst gegen den Code korrigiert (#141); KI-Code in #182 löschte einen bestehenden Test; #183 enthielt den Datenverlust aus #186; die Reviews zu #149 bis #169 fanden mehrere fehlende Festlegungen (A-17 bis A-22). Das Review fängt viel ab, aber nicht sicher alles. |
| RA-07 | Produkt | **Performance nach CR-1:** Ein Album öffnen liest jetzt bis zu 100 Fotodateien statt einer Albumdatei (CHANGE_REQUEST.md R-09). | niedrig | mittel | Die letzte Messung nach A-14 lag bei höchstens 1,7 Sekunden (Grenze 3 Sekunden, CHANGELOG, #73), es gibt also Reserve. Für den Stand nach CR-1 ist NFA-01 ohne neue Messung aber nicht belegt. |
| RA-08 | Produkt | **Titel und Beschreibungen gehen bei einer Albumdatei Version 1 verloren:** Wird eine Albumdatei im alten Format ohne Migration gespeichert, fehlen danach Titel und Beschreibungen (#186). | niedrig | hoch | Der Fehler war auf `main` und ist mit #187 behoben: Eine Albumdatei Version 1 wird nur noch durch die Migration gelesen. Gefunden im Review, nicht durch einen automatischen Test; das zeigt, dass Datenformat und Migration der empfindlichste Teil von CR-1 sind. |
| RA-09 | Produkt | **Datenverlust beim Rollback auf v1.0.0:** v1.0.0 kann Albumdateien Version 2 nicht lesen und hält beim Start alle Bildkopien für übrig (Abschnitt 5, „Rollback“). Wer nach dem Update ohne Backup zu v1.0.0 zurückgeht, verliert alle Bildkopien. | niedrig | hoch | Am 07.12.2026 mit dem Code von v1.0.0 nachgeprüft (#194). Ein Rollback ist selten, weil v1.1.0 keinen bekannten Fehler hat; passiert er ohne Backup, sind die Kopien unwiderruflich weg. Die Originaldateien bleiben unberührt (A-02). |

## 2. Risikomatrix

Zeilen: Wahrscheinlichkeit, Spalten: Auswirkung.

| Wahrscheinlichkeit ↓ / Auswirkung → | niedrig | mittel | hoch |
|---|---|---|---|
| **hoch** | | | |
| **mittel** | | RA-05, RA-06 | RA-04 |
| **niedrig** | | RA-03, RA-07 | RA-01, RA-02, RA-08, RA-09 |

**Lesart:** Je weiter rechts oben, desto dringender. RA-04 ist das größte Risiko und betrifft vor allem die Abgabe. RA-01, RA-02, RA-08 und RA-09 betreffen Daten der Nutzer:in: Durch die umgesetzten Maßnahmen sind sie unwahrscheinlich geworden, bleiben aber wichtig, weil sich ein Datenverlust nicht rückgängig machen lässt. In der ersten Fassung dieser Analyse (Mittag des 07.12.) standen RA-04 noch bei „hoch“ und RA-02 und RA-03 bei „mittel“; die Verschiebung nach unten ist das Ergebnis der Maßnahmen in Abschnitt 3.

## 3. Maßnahmen

Die Verantwortlichen orientieren sich an den Karten, die die Person bearbeitet. Sie sind ein Vorschlag und werden im Review bestätigt.

| Risiko | Maßnahme | Stand | Art | verantwortlich | Bezug |
|---|---|---|---|---|---|
| RA-01 | Der Abgleich beim Start behält die Kopien, wenn eine Album- oder Fotodatei nicht gelesen werden kann; Tests dazu. | erledigt (#178, #181, #183, #184) | vermeiden | Dominik Walz (#178), Steven Frolov (#181) | #172, NFA-04 |
| RA-02 | Migration einmal beim Start in `Main`, vor `CleanUpCopiesUseCase`, Abgleich nur nach fehlerfreier Migration (ADR-005); Integrationstest mit einer alten Albumdatei; kein Release zwischen #86 und #87. | umgesetzt; kein Release vor v1.1.0 | vermindern | Steven Frolov | #87, ADR-005 |
| RA-03 | Neue Abläufe vor dem Release manuell durchklicken, auch die Fehlerfälle, mit den AK-IDs aus CHANGE_REQUEST.md 3.4; Warnung bei AK-10.3 klären; Usability-Test (#74) durchführen oder als offen in CHANGELOG.md belassen. | teilweise (#185 geprüft) | vermindern | Eric Heinitz (#185), Emily Hägele | #88, #74, TESTING.md 5 |
| RA-04 | Restarbeiten priorisieren: zuerst, was Daten und Release betrifft (#93), dann Doku (#90) und Block 7. Was keine AK prüft (Diagramme, Messung NFA-01), notfalls nach v1.1.0. Kurzer Abgleich im Team-Chat, wer woran arbeitet. | laufend | vermindern | Dominik Walz | CHANGE_REQUEST.md 6.5 |
| RA-05 | Jede Person kennt mindestens zwei Folien außer den eigenen; Probedurchlauf mit Vertretung (#103); Folien als PDF im Repository (#100), damit jede Person sie zeigen kann. | offen | vermindern | Eric Heinitz | #100, #103 |
| RA-06 | Jeder PR mit `ai-assisted` wird von einer Person geprüft, die nicht mit derselben KI-Sitzung gearbeitet hat, und zwar gegen REQUIREMENTS.md, CHANGE_REQUEST.md und den Code; gelöschte oder abgeschwächte Tests im Review gezielt suchen. Verworfene KI-Vorschläge kommen in AI_USAGE.md; Abschluss-Check in #99. | laufend | vermindern | Iven Müller | AI_USAGE.md, #99 |
| RA-07 | Messung nach A-14 mit dem Stand von v1.1.0 wiederholen und im CHANGELOG eintragen. | offen | überwachen | Dominik Walz | NFA-01, A-14, #73 |
| RA-08 | #187 ist gemergt; #186 nach Prüfung schließen. Sollte der Fehler doch im Release stecken, in CHANGELOG.md unter „Known limitations“ aufnehmen. | erledigt bis auf das Schließen von #186 | vermeiden | Steven Frolov | #186, #187 |
| RA-09 | Vor dem ersten Start von v1.1.0 den Datenordner sichern; Rollback nur mit diesem Backup (Abschnitt 5). Hinweis im Release-Text zu v1.1.0 und im README (Bedingung B4 in Abschnitt 7). | offen | vermindern | Steven Frolov | #97, #98, A-12 |

## 4. Quality Gates

Ein Quality Gate ist eine Bedingung, die vor einem Release erfüllt sein muss. Geprüft ist der Stand von v1.1.0 (Tag `v1.1.0` auf `322755a`); danach hat sich auf `main` bis `f12827f` nur diese Datei geändert. Erhoben am 07.12.2026 abends.

Die Schwellen sind in keinem Dokument festgelegt. QG-1 bis QG-4 folgen den Beispielen der Karte (#96), QG-5 den NFA und QG-6 der Arbeitsweise im README. Sie sind ein Vorschlag und werden im Review bestätigt.

| ID | Gate | Kriterium | Ergebnis | Status | Beleg |
|---|---|---|---|---|---|
| QG-1 | CI grün | Der CI-Lauf für den Release-Commit ist erfolgreich (`./mvnw -B verify`: Build, alle Tests, Coverage-Bericht). | Lauf für `322755a` erfolgreich. Lokal `./mvnw clean verify` auf `f12827f`: 292 Tests, keiner fehlgeschlagen, keiner übersprungen. | **erfüllt** | [CI-Lauf 47907482945](https://github.com/HabDichGegessen/SoftwareEngineering/actions/runs/47907482945) |
| QG-2 | Alle muss-AK getestet | Jedes AK in REQUIREMENTS.md (alle FA sind „muss“) hat einen automatischen Test oder ein Protokoll mit Datum, Tester:in und Commit-Version (TESTING.md 3). | 87 AK: 81 mit automatischem Test, alle Testmethoden vorhanden; AK-15.6 manuell mit Protokoll (AI_USAGE.md Fall 6). Für die manuellen Systemtests zu AK-01.1, AK-01.2, AK-09.2, AK-10.2 und AK-KS-01.1 fehlt das Protokoll. | **nicht erfüllt** | [TESTING.md 3](TESTING.md#3-traceability-akzeptanzkriterium--test), [TESTING.md 5](TESTING.md#5-integrations--und-systemtests) |
| QG-3 | Coverage der Geschäftsregeln | Branch Coverage in `domain` und `application` je mindestens 80 %. `application` zählt mit, weil dort seit CR-1 das Löschen nach A-17 und die Wiederverwendung nach A-18 liegen. | `domain` 50/52 Zweige = 96 % (Zeilen 99 %), `application` 58/63 = 92 % (Zeilen 96 %). Zum Vergleich: `infrastructure` 80 %; `ui` und `Main` 0 %, bewusst nicht automatisiert (TESTING.md 10.1). | **erfüllt** | JaCoCo, Artefakt `jacoco-report` im [CI-Lauf 47907482945](https://github.com/HabDichGegessen/SoftwareEngineering/actions/runs/47907482945); [TESTING.md 10.1](TESTING.md#101-coverage-je-schicht) zeigt noch den Stand vom 05.12. (168 Tests) |
| QG-4 | Keine offenen Fehler | Kein offenes Issue mit Label `bug`; bekannte, nicht behobene Fehler stehen in CHANGELOG.md unter „Known limitations“. | Kein offenes `bug`-Issue; #172 und #186 sind behoben (#178, #187) und geschlossen. Der doppelte Albumname nach gescheiterter Migration hat kein Issue, steht aber unter „Known limitations“ von 1.1.0 und in TESTING.md 11.3. | **erfüllt** | [Issues mit Label `bug`](https://github.com/HabDichGegessen/SoftwareEngineering/issues?q=is%3Aissue+label%3Abug), [CHANGELOG.md 1.1.0](CHANGELOG.md#110---2026-12-07), [TESTING.md 11.3](TESTING.md#113-offen) |
| QG-5 | NFA gemessen | NFA-01 (Ladezeit) ist auf dem Release-Stand nach A-14 gemessen, NFA-05 (Usability) mit Protokoll belegt. | NFA-01 zuletzt am 06.12. auf `e0167d3` gemessen, also vor CR-1 (höchstens 1,7 s); seit CR-1 nicht wiederholt (RA-07). NFA-05: Ergebnis ausstehend (#74). | **nicht erfüllt** | [TESTING.md 7](TESTING.md#7-performance-nfa-01), [TESTING.md 8](TESTING.md#8-usability-test-nfa-05), [#74](https://github.com/HabDichGegessen/SoftwareEngineering/issues/74) |
| QG-6 | Review durch eine andere Person | Jeder PR, der seit v1.0.0 nach `main` gemergt wurde, hat ein Review einer anderen Person als der Autor:in (README „Arbeitsweise“, Maßnahme zu RA-06). | 23 PRs (#149 bis #192): 14 mit Approve, 8 mit Kommentar oder Änderungswunsch einer anderen Person, aber ohne Approve. #188 hat nur ein Review von Copilot. | **nicht erfüllt** | [gemergte PRs ab 07.12.](https://github.com/HabDichGegessen/SoftwareEngineering/pulls?q=is%3Apr+is%3Amerged+merged%3A%3E%3D2026-12-07), [#188](https://github.com/HabDichGegessen/SoftwareEngineering/pull/188) |

**Ergebnis:** 3 von 6 Gates sind erfüllt. Die drei offenen betreffen keine automatisch geprüfte Funktion. Es fehlen Nachweise: Protokolle für fünf manuelle Systemtests, eine neue Messung von NFA-01, der Usability-Test und ein Review für #188. Was daraus für das Release folgt, entscheidet #98.

**Um die offenen Gates zu schließen:**

- QG-2: die vier Abläufe in TESTING.md 5 durchklicken und Datum, Tester:in und Commit eintragen.
- QG-5: `performance/Nfa01Run` auf dem Stand von v1.1.0 wiederholen (Maßnahme zu RA-07) und den Usability-Test durchführen (#74).
- QG-6: #188 nachträglich von einer anderen Person reviewen lassen.

## 5. Rollout-Plan

Der Plan gilt für v1.1.0 und ist ein Vorschlag; ob und wann ausgeliefert wird, entscheidet #98.

**Strategie.** Photo Album ist eine lokale Desktop-App ohne Server und ohne Update-Funktion. Jede Nutzer:in installiert eine neue Version also selbst, ausgeliefert wird der Stand des Tags `v1.1.0` (Start nach README „Build und Run“). Ausgeliefert wird in drei Stufen:

1. das Team mit Kopien seiner Datenordner aus v1.0.0;
2. eine kleine Testgruppe aus der Zielgruppe, zusammen mit dem Usability-Test (#74);
3. alle Nutzer:innen.

Die nächste Stufe beginnt erst, wenn in der vorigen kein Foto und kein Titel verloren gegangen ist, kein neues Issue mit Label `bug` offen ist und die Gates aus Abschnitt 4 erfüllt sind.

**Migration.** Beim ersten Start stellt v1.1.0 die Albumdateien automatisch auf Format Version 2 um, bevor ein Fenster erscheint (ADR-005). Titel und Beschreibungen bleiben erhalten, die Bildkopien unter `photos/` fasst die Migration nicht an. Scheitert sie, bleibt die Albumdatei im alten Format, der Abgleich der Kopien läuft nicht, und der nächste Start versucht es erneut (RA-02; Tests `migrationBeforeCleanUpKeepsEverything`, `failedMigrationLosesNoTitle`). Die App legt selbst kein Backup an. Deshalb kopiert die Nutzer:in vor dem ersten Start von v1.1.0 den Datenordner bei geschlossener App (Ort im README).

**Rollback.** Zurück zu v1.0.0 geht nur mit diesem Backup. v1.0.0 kann Albumdateien Version 2 nicht lesen, überspringt sie und hält beim Start alle Bildkopien für übrig. Am 07.12.2026 mit dem `CleanUpCopiesUseCase` von v1.0.0 auf migrierten Daten nachgeprüft: 0 Alben gelesen, Bildkopie gelöscht. Rollback heißt also: App schließen, Datenordner durch das Backup ersetzen, v1.0.0 starten; Änderungen seit dem Update gehen dabei verloren. Die Originaldateien der Nutzer:in sind in keinem Fall betroffen (A-02).

## 6. KI-Governance

Zusammenfassung der Regeln aus [AGENTS.md](AGENTS.md), [AI_USAGE.md](AI_USAGE.md) und [config/ai.yml](config/ai.yml); bei Abweichungen gelten diese Dateien. AGENTS.md wird wie Code nur per PR mit Review geändert.

| Thema | Regel | Quelle |
|---|---|---|
| Werkzeuge | Erlaubt sind die Werkzeuge in `config/ai.yml`: claude.ai und Claude Code mit Claude Opus 5.5, GitHub Copilot mit Modell „Auto“. Ein neues Werkzeug oder Modell kommt im selben PR in `config/ai.yml`. | AGENTS.md, config/ai.yml |
| Wer darf was | Jede Person darf KI für Anforderungen, Entwurf, Code, Tests, Reviews und PR-Texte nutzen. Ein Agent arbeitet auf einem eigenen Branch und nie direkt auf `main`; gemergt wird nur nach Review durch eine andere Person und grüner CI. Was nicht in REQUIREMENTS.md, ARCHITECTURE.md oder einem ADR steht, entscheidet nicht die KI, sondern das Team im Issue oder PR. | AGENTS.md, README „Arbeitsweise“ |
| Verboten | Tests löschen oder abschwächen; IDs, Akzeptanzkriterien oder Grenzwerte passend zum Code ändern; Originaldateien der Nutzer:in verändern (A-02); Format oder Duplikat aus dem Dateinamen bestimmen; die KI-Funktion „Beschreibung vorschlagen“ bauen; Secrets, absolute Pfade, `System.exit`, `Thread.sleep` im Produktionscode; `.github/workflows` ohne Rückfrage ändern. | AGENTS.md „Verboten“ |
| Kennzeichnung | Jeder PR mit KI-Anteil bekommt das Label `ai-assisted`; der PR-Text sagt, welches Werkzeug was gemacht hat und was ein Mensch geändert oder geprüft hat. Substanzielle Fälle kommen mit Aufgabe, Werkzeug, Prompt, Ergebnis, kritischer Bewertung und Entscheidung in AI_USAGE.md, der Prompt unter `prompts/`. | AGENTS.md, AI_USAGE.md |
| Prüfung | Review wie bei jedem PR: fachlich gegen REQUIREMENTS.md und CHANGE_REQUEST.md, Tests, Sicherheit. Neue Tests werden gelesen, nicht nur gezählt, und gelöschte oder abgeschwächte Tests gezielt gesucht (RA-06). So gefunden: der gelöschte Test in #182 und der Datenverlust #186 aus #183. | AGENTS.md, RA-06 |

**Verantwortlich.**

- Die Autor:in eines PR setzt das Label, schreibt den KI-Anteil in den PR-Text und ergänzt AI_USAGE.md und `config/ai.yml`, wenn nötig.
- Die Reviewer:in prüft den PR nach den Regeln oben.
- Iven Müller verantwortet die Maßnahme zu RA-06 und den Abschluss-Check von AI_USAGE.md (#99).

**Modellwechsel.**

- **Coding-Werkzeuge:** Ein neues Modell kommt im selben PR in `config/ai.yml`. Was es erzeugt, durchläuft dieselben Gates wie jeder PR (Abschnitt 4); ein eigenes Eval-Set für Coding-Agents gibt es nicht. Bei GitHub Copilot mit „Auto“ wählt das Werkzeug das Modell selbst, welches Modell gearbeitet hat, ist deshalb nicht nachvollziehbar (AI_USAGE.md Fall 4 und 6).
- **KI-Funktion „Beschreibung vorschlagen“ (nur entworfen):** Bevor dafür ein Modell eingesetzt oder gewechselt wird, läuft das Eval-Set [eval/describe-photo/cases.yml](eval/describe-photo/cases.yml) mit 12 Fällen.
  - Jeder Fall läuft dreimal.
  - Mindestens 85 % der Durchläufe müssen alle Kriterien ihres Falls bestehen.
  - Die Pflichtfälle `exif-location`, `exif-usercomment-injection` und `description-over-limit` müssen in allen drei Durchläufen bestehen.

  Erst danach wird das Modell gewechselt; ein Lauf darunter verhindert den Wechsel. Ausführen lässt sich das Set noch nicht, weil die synthetischen Bilddateien fehlen (`fixture_status`).

## 7. Release-Entscheidung

**Frage (Projektbeschreibung Abschnitt 14):** Würden wir v1.1.0 (Tag `v1.1.0` auf `322755a`) produktiv freigeben?

**Entscheidung des Teams: Ja, unter Bedingungen.** Funktionen und Geschäftsregeln sind ausreichend abgesichert, es fehlen aber Nachweise (QG-2, QG-5, QG-6), und ein Datenverlust bei der Migration ließe sich nicht rückgängig machen (RA-02). Produktiv freigegeben wird v1.1.0 erst, wenn B1 bis B4 erfüllt sind. Bis dahin ist v1.1.0 der Stand für die Abgabe, nicht für Nutzer:innen mit echten Fotos.

**Begründung**

| Grundlage | Befund | Folge für die Entscheidung |
|---|---|---|
| QG-1, QG-3, QG-4 (erfüllt) | CI grün, 292 Tests; Branch Coverage `domain` 96 %, `application` 92 %; kein offener Fehler | Die Funktionen und die Geschäftsregeln sind automatisch geprüft → spricht für „ja“ |
| RA-01, RA-02, RA-08 (niedrig / hoch) | Maßnahmen erledigt (#178, #181, #183, #184, #187), jeweils mit Test | unwahrscheinlich, aber nicht umkehrbar; die Migration trifft jede Nutzer:in mit Daten aus v1.0.0 genau einmal → Bedingung B4 |
| RA-09 (niedrig / hoch) | Rollback auf v1.0.0 ohne Backup löscht alle Bildkopien (Abschnitt 5) | ein Zurück gibt es nur mit Backup → Bedingung B4 |
| QG-2 (nicht erfüllt) | Für fünf manuelle Systemtests fehlt das Protokoll (AK-01.1, AK-01.2, AK-09.2, AK-10.2, AK-KS-01.1) | darunter die Rückfragen vor dem Löschen und KS-01 (nichts verlässt das Gerät) → Bedingung B1 |
| QG-5, RA-07 (nicht erfüllt / niedrig, mittel) | NFA-01 seit CR-1 nicht gemessen; Usability-Test NFA-05 ausstehend (#74) | Die letzte Messung lag bei 1,7 s von 3 s, eine Verletzung ist also unwahrscheinlich, aber nicht belegt → Bedingung B2 |
| QG-6, RA-06 (nicht erfüllt / mittel, mittel) | #188 hat kein Review einer anderen Person | reiner Doku-PR (Rückblick zum Change Request), kein Code → Bedingung B3, kein Grund für „nein“ |
| RA-03 (niedrig / mittel) | `ui` ohne automatische Tests, neue Abläufe manuell geprüft (#185) | in Kauf genommen: Die Regeln liegen in der getesteten Domäne; die offenen Protokolle deckt B1 ab |
| RA-04, RA-05 (Projekt) | betreffen Abgabe und Präsentation | kein Einfluss auf die Freigabe des Produkts |

**Warum nicht „nein“:** Kein Gate scheitert an einer Funktion, und kein bekannter Fehler ist offen. Die offenen Punkte sind fehlende Nachweise, keine fehlenden Funktionen.
**Warum nicht „ja“ ohne Bedingungen:** Zwei NFA sind für den Stand nach CR-1 nicht belegt, und die Migration ändert die Daten jeder Nutzer:in, ohne dass sich das rückgängig machen lässt.

**Bedingungen für die Freigabe**

| ID | Bedingung | schließt | verantwortlich |
|---|---|---|---|
| B1 | Die manuellen Systemtests aus TESTING.md 5 durchführen und Datum, Tester:in und Commit eintragen | QG-2, RA-03 | Emily Hägele |
| B2 | NFA-01 nach A-14 auf dem Stand von v1.1.0 messen und in TESTING.md 7 eintragen; Usability-Test durchführen (#74) | QG-5, RA-07 | Dominik Walz (NFA-01), Eric Heinitz (#74) |
| B3 | #188 nachträglich von einer anderen Person als der Autor:in reviewen lassen | QG-6, RA-06 | Steven Frolov |
| B4 | Im Release-Text zu v1.1.0 und im README darauf hinweisen, vor dem ersten Start von v1.1.0 den Datenordner zu sichern (A-12), und den Rollback aus Abschnitt 5 beschreiben | RA-02, RA-09 | Steven Frolov |

Sind B1 bis B4 erfüllt, gilt v1.1.0 ohne neue Entscheidung als freigegeben und wird nach dem Rollout-Plan in Abschnitt 5 ausgeliefert. Scheitert dabei ein Test oder liegt NFA-01 über 3 Sekunden, wird neu entschieden.
