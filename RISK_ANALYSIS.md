# RISK_ANALYSIS.md · Photo Album

Release- und Risikoanalyse zum Abschluss (Software Engineering II.1, Block 7, Projektbeschreibung Abschnitt 14). Dieser Teil (#95) enthält die Risiken, die Risikomatrix und die Maßnahmen. Quality Gates (#96), Rollout-Plan und KI-Governance (#97) sowie die Release-Entscheidung (#98) folgen in eigenen Karten.

Stand: `main` am 07.12.2026 abends, nach dem Merge der Impact Analysis (#149, #150, #156), der Umsetzung des Change Request (#169, #171, #179, #181 bis #185) und der Fehlerbehebungen #178 und #187.

Die Risiken heißen RA-01 bis RA-08, damit sie nicht mit R-01 bis R-10 aus CHANGE_REQUEST.md verwechselt werden.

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

## 2. Risikomatrix

Zeilen: Wahrscheinlichkeit, Spalten: Auswirkung.

| Wahrscheinlichkeit ↓ / Auswirkung → | niedrig | mittel | hoch |
|---|---|---|---|
| **hoch** | | | |
| **mittel** | | RA-05, RA-06 | RA-04 |
| **niedrig** | | RA-03, RA-07 | RA-01, RA-02, RA-08 |

**Lesart:** Je weiter rechts oben, desto dringender. RA-04 ist das größte Risiko und betrifft vor allem die Abgabe. RA-01, RA-02 und RA-08 betreffen Daten der Nutzer:in: Durch die umgesetzten Maßnahmen sind sie unwahrscheinlich geworden, bleiben aber wichtig, weil sich ein Datenverlust nicht rückgängig machen lässt. In der ersten Fassung dieser Analyse (Mittag des 07.12.) standen RA-04 noch bei „hoch“ und RA-02 und RA-03 bei „mittel“; die Verschiebung nach unten ist das Ergebnis der Maßnahmen in Abschnitt 3.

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

## 4. Quality Gates

folgt in #96

## 5. Rollout-Plan

folgt in #97

## 6. KI-Governance

folgt in #97

## 7. Release-Entscheidung

folgt in #98
