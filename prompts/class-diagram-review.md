# Klassendiagramm-Review

Prompt für AI_USAGE.md, Fall 2 (Block 3, Folie 48 und 50).

```
Du bist ein erfahrener Software-Architekt und reviewst unser Klassendiagramm kritisch.

Kontext: Lies dir genau diese Dateien durch:
- ARCHITECTURE.md (Schichten, Ports, Geschäftsregeln, Entscheidungen)
- klassendiagramm.svg (unser Klassendiagramm)
- sequenz-foto-hinzufuegen.svg und sequenz-album-loeschen.svg (unsere Sequenzdiagramme)

Führe genau diese drei Prüfungen durch:
1. Regel-Check: Nenne für jede Geschäftsregel aus ARCHITECTURE.md die Klasse, in der sie geprüft wird. Fehlt eine? Liegt eine in der Oberfläche?
2. Konsistenz-Check: Gibt es eine Nachricht in einem Sequenzdiagramm ohne passende Operation im Klassendiagramm?
3. Kopplungs-Check: Welche Klasse hat die meisten Abhängigkeiten? Ist das begründet?

Regeln:
- Beziehe dich nur auf die angehängten Dateien. Erfinde keine Klassen, Anforderungen oder Zahlen.
- Nenne bei jedem Befund die genaue Stelle (Klasse, Methode, Diagramm).

Ergebnis: eine Tabelle mit höchstens 5 Vorschlägen (Nr. | Check | Befund | Vorschlag | Begründung).
```
