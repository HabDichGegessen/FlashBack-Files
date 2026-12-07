# RISK_ANALYSIS.md · Photo Album

Release- und Risikoanalyse zum Abschluss (Software Engineering II.1, Block 7, Projektbeschreibung Abschnitt 14). Dieser Teil (#95) enthält die Risiken, die Risikomatrix und die Maßnahmen. Quality Gates (#96), Rollout-Plan und KI-Governance (#97) sowie die Release-Entscheidung (#98) folgen in eigenen Karten.

Stand: `main` am 07.12.2026, nach dem Merge der Impact Analysis (#149, #150, #156), der ersten Teile von #86 (#169, #171) und der Fehlerbehebung zu R-01 (#178).

## 1. Risiken

**Skalen.** Wahrscheinlichkeit: *niedrig* (nur bei einer seltenen Verkettung von Umständen), *mittel* (kann im normalen Betrieb oder Projektverlauf vorkommen), *hoch* (ist ohne Gegenmaßnahme zu erwarten). Auswirkung: *niedrig* (lästig, ohne Folgen für Daten oder Abgabe), *mittel* (eine Funktion oder ein Artefakt ist beeinträchtigt, lässt sich aber beheben), *hoch* (Daten der Nutzer:in gehen verloren oder ein Pflichtartefakt fehlt bei der Abgabe).

| ID | Art | Risiko | Wahrscheinlichkeit | Auswirkung | Begründung |
|---|---|---|---|---|---|
| R-01 | Produkt | **Datenverlust beim Start:** Ist eine Albumdatei beschädigt, überspringt `FileAlbumRepository.findAll` sie, und `CleanUpCopiesUseCase` löscht beim nächsten Start alle Bildkopien dieses Albums (#172, CHANGE_REQUEST.md R-02). | niedrig | hoch | Albumdateien werden über eine temporäre Datei geschrieben (NFA-02), eine beschädigte Datei entsteht also nur selten, etwa durch einen Fehler des Datenträgers oder eine Änderung von Hand. Passiert es aber, sind die Bildkopien unwiderruflich weg; das Original der Nutzer:in bleibt zwar erhalten (A-02), Titel, Beschreibung und Zuordnung zum Album nicht. **Stand 07.12.2026:** behoben mit #178 (#172 geschlossen); das Risiko bleibt für defekte Fotodateien ab CR-1 bestehen. |
| R-02 | Produkt | **Datenverlust bei der Migration auf CR-1:** Mit CR-1 ändert sich das Dateiformat (`formatVersion` 2, ADR-005). Läuft der Abgleich beim Start vor oder ohne vollständige Migration, hält er Kopien migrierter Fotos für übrig und löscht sie (CHANGE_REQUEST.md R-01, R-08). | mittel | hoch | Jede Nutzer:in mit Daten aus v1.0.0 durchläuft die Migration genau einmal; ein Fehler in Reihenfolge oder Format trifft also alle. Die Umsetzung (#87) ist noch offen und unter Zeitdruck (R-04). |
| R-03 | Produkt | **Fehler in der Oberfläche bleiben unentdeckt:** `ui` hat 0 % Coverage (TESTING.md 10.1), der Usability-Test für NFA-05 steht noch aus (#74, CHANGELOG „Known limitations“). Mit CR-1 kommen Tags, Filter und „Foto in weiteres Album“ dazu (#88). | mittel | mittel | Die Oberfläche wird nur manuell geprüft. Neue Abläufe unter Zeitdruck erhöhen die Chance, dass ein Fehlerfall nicht durchgeklickt wird. Die Regeln selbst liegen in der getesteten Domäne, deshalb ist die Auswirkung begrenzt. |
| R-04 | Projekt | **Change Request bis zur Abgabe nicht fertig:** Die Impact Analysis schätzt rund 50 Stunden (CHANGE_REQUEST.md 6.4, R-10); verbindliche Abgabe ist der Tag `final`. | hoch | hoch | Am 07.12.2026 sind #86 erst teilweise und #87, #88 noch nicht umgesetzt. Ohne CR-1 fehlen Release v1.1.0 und ein Teil der Punkte „Change Request analysiert und umgesetzt“ (Projektbeschreibung 16.1). |
| R-05 | Projekt | **Ausfall einer Person vor der Präsentation:** Jemand wird krank oder ist verhindert. | mittel | mittel | Fünf Personen im Dezember; die Präsentation zählt 30 % der Note (Projektbeschreibung 16). Die anderen können übernehmen, wenn sie den Teil kennen. |
| R-06 | Projekt | **Fehler aus KI-Ergebnissen gelangen in die Abgabe:** Viele PRs tragen das Label `ai-assisted`; eine KI-Ausgabe kann plausibel klingen und trotzdem falsch sein. | mittel | mittel | Belegt im eigenen Projekt: In AI_USAGE.md Fall 3 wurde eine Begründung zuerst falsch beurteilt und erst im Review gegen den Code korrigiert (#141); die Reviews zu #149 bis #169 haben mehrere fehlende Festlegungen gefunden (A-17 bis A-22). Das Review fängt viel ab, aber nicht alles. |
| R-07 | Produkt | **Performance nach CR-1:** Ein Album öffnen liest künftig bis zu 100 Fotodateien statt einer Albumdatei (CHANGE_REQUEST.md R-09). | niedrig | mittel | Die letzte Messung nach A-14 lag bei höchstens 1,7 Sekunden (Grenze 3 Sekunden, CHANGELOG, #73), es gibt also Reserve. Ohne neue Messung ist NFA-01 für v1.1.0 aber nicht belegt. |

## 2. Risikomatrix

Zeilen: Wahrscheinlichkeit, Spalten: Auswirkung.

| Wahrscheinlichkeit ↓ / Auswirkung → | niedrig | mittel | hoch |
|---|---|---|---|
| **hoch** | | | R-04 |
| **mittel** | | R-03, R-05, R-06 | R-02 |
| **niedrig** | | R-07 | R-01 |

**Lesart:** Je weiter rechts oben, desto dringender. R-04 ist das größte Risiko und betrifft vor allem die Abgabe. R-02 und R-01 betreffen Daten der Nutzer:in und sind deshalb trotz geringerer Wahrscheinlichkeit wichtiger als R-03, R-05 und R-06: Ein Datenverlust lässt sich nicht rückgängig machen.

## 3. Maßnahmen

Die Verantwortlichen orientieren sich an den Karten, die die Person schon bearbeitet. Sie sind ein Vorschlag und werden im Review bestätigt.

| Risiko | Maßnahme | Art | verantwortlich | Bezug |
|---|---|---|---|---|
| R-01 | Erledigt für Albumdateien: Der Abgleich beim Start behält die Kopien, wenn eine Albumdatei defekt ist (#178). Mit CR-1 dasselbe für Fotodateien sicherstellen (#87); Test dazu. | vermeiden | Dominik Walz (#178), für Fotodateien Steven Frolov | #172, #178, #87, NFA-04 |
| R-02 | Migration einmal beim Start in `Main`, vor `CleanUpCopiesUseCase` (ADR-005); Integrationstest mit einer alten Albumdatei und Bildkopien (CHANGE_REQUEST.md 6.2); kein Release zwischen #86 und #87. | vermindern | Steven Frolov | #87, ADR-005 |
| R-03 | Neue Abläufe aus #88 vor dem Release einmal manuell durchklicken, auch die Fehlerfälle, mit den AK-IDs aus CHANGE_REQUEST.md 3.4 als Protokoll; Usability-Test (#74) durchführen oder als offen in CHANGELOG.md belassen. | vermindern | Emily Hägele | #88, #74, TESTING.md 5 |
| R-04 | Reihenfolge nach CHANGE_REQUEST.md 6.5; zuerst Teile, die Daten betreffen (#86, #87). Was keine AK prüft (Diagramme, Messung NFA-01), notfalls nach v1.1.0 verschieben. Täglicher kurzer Abgleich im Team-Chat, wer woran arbeitet. | vermindern | Dominik Walz | CHANGE_REQUEST.md 6.4, 6.5 |
| R-05 | Jede Person kennt mindestens zwei Folien außer den eigenen; Probedurchlauf mit Vertretung (#103); Folien als PDF im Repository (#100), damit jede Person sie zeigen kann. | vermindern | Eric Heinitz | #100, #103 |
| R-06 | Jeder PR mit `ai-assisted` wird von einer Person geprüft, die nicht mit derselben KI-Sitzung gearbeitet hat, und zwar gegen REQUIREMENTS.md, CHANGE_REQUEST.md und den Code. Verworfene oder korrigierte KI-Vorschläge kommen in AI_USAGE.md; Abschluss-Check in #99. | vermindern | Iven Müller | AI_USAGE.md, #99 |
| R-07 | Messung nach A-14 mit dem Stand von v1.1.0 wiederholen und im CHANGELOG eintragen. | überwachen | Dominik Walz | NFA-01, A-14, #73 |

## 4. Quality Gates

folgt in #96

## 5. Rollout-Plan

folgt in #97

## 6. KI-Governance

folgt in #97

## 7. Release-Entscheidung

folgt in #98
