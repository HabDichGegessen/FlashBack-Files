# REQUIREMENTS.md · Photo Album

Anforderungen an das Photo Album (Software Engineering II.1, Block 2).

## 1. Stakeholder und Systemgrenze

### 1.1 Stakeholder

| ID | Stakeholder | Interesse | Einfluss | Anforderung, die nur dieser Stakeholder stellt |
|---|---|---|---|---|
| S1 | Primäre Nutzer:innen | hoch | hoch | Ein Album muss sich ohne Anleitung anlegen lassen. |
| S2 | Auftraggeber | hoch | hoch | Spätere Änderungswünsche müssen sich umsetzen lassen, ohne die App umzubauen. |
| S3 | Entwicklungsteam | hoch | mittel | Die Regeln für Alben und Fotos müssen sich ohne Oberfläche testen lassen. |
| S4 | Betrieb, Datenschutz, Recht | mittel | hoch | Wenn ein Foto oder Album gelöscht wird, müssen die Bilddaten wirklich von der Festplatte verschwinden. |
| S5 | Indirekte Stakeholder (abgebildete Personen, Eltern minderjähriger Nutzer:innen) | niedrig | niedrig | Fotos dürfen die App nicht verlassen, ohne dass die Nutzerin es ausdrücklich will. |
| S6 | Support (indirekt) | niedrig | niedrig | Bei einem Fehler muss die App eine verständliche Meldung zeigen, die die Nutzerin dem Support nennen kann. |

**Begründungen**
- **S1 Einfluss hoch:** Das Produkt wird für die Nutzer:innen gebaut; sie stehen dem System am nächsten.
- **S4 Einfluss hoch**, obwohl Datenschutz die App nie benutzt: Er kann einen Release blockieren. Nähe zum System heißt nicht automatisch Einfluss.
- **S6 als eigene Zeile:** Der Support will Fehler nachvollziehen können – ein anderes Interesse als die übrigen indirekten Stakeholder.

### 1.2 Systemgrenze

![Kontextdiagramm Photo Album](design/kontextdiagramm.svg)

**Im System:** Albumverwaltung, Fotoverwaltung, Geschäftsregeln, Oberfläche als Desktop-App mit lokaler Datenhaltung.

**Schnittstellen**

| Schnittstelle | Was fließt |
|---|---|
| Nutzerin ↔ App | Bedienung; Anzeige und Meldungen zurück |
| Originale der Nutzerin → App | Bilddatei wird nur gelesen, nie verändert oder gelöscht |
| App ↔ eigene Ablage | Albumdaten und eine eigene Kopie jeder Bilddatei je Album lesen, schreiben, löschen |
| App → KI-Dienst (optional) | wird nur entworfen, nicht angebunden |

**Begründungen**
- **Dateisystem in zwei Nachbarn geteilt:** Die Originale der Nutzerin liest die App nur; was die App selbst speichert, liegt in ihrer eigenen Ablage. So ist an der Systemgrenze sichtbar, dass die App Originale nie verändert oder löscht.
- **Eigene Kopie je Album:** Die App arbeitet mit Kopien in ihrer Ablage, nicht mit den Originalen. So bleibt ein Album benutzbar, auch wenn die Nutzerin das Original verschiebt, und das Löschen eines Albums berührt kein anderes Album.
- **Gestrichelt und ohne Pfeil:** Der KI-Dienst wird nur entworfen, nicht angebunden; die Punkte außerhalb des Auftrags werden gar nicht gebaut. Mit beiden tauscht die App nichts aus.
- **Nur Nachbarn mit Schnittstelle:** Die übrigen Stakeholder (1.1) stellen Anforderungen, tauschen aber nichts mit der App aus.

**Bewusst außerhalb des Auftrags – wird nicht gebaut:** Cloud · Login · Chat · Bezahlen · Teilen von Alben oder Fotos.

## 2. Use Cases

### 2.1 Use-Case-Diagramm

![Use-Case-Diagramm Photo Album](design/use-case-diagramm.svg)

**Korrekturen gegenüber dem Diagramm auf Folie 12**

| Korrektur | Grund |
|---|---|
| ergänzt: Album umbenennen, Album löschen, Foto entfernen, Foto beschreiben | fehlten gegenüber der Pflichtfunktionalität |
| entfernt: „Eingaben validieren“ | kein Ziel der Nutzerin, sondern ein Schritt in anderen Use Cases |
| entfernt: „Beschreibung per KI vorschlagen“ und Akteur KI-Dienst | die KI-Funktion wird nicht gebaut, nur entworfen |
| Dateisystem ist kein Akteur | technische Umgebung ohne eigenes Ziel |
| „Foto anzeigen“ ist Teil von „Album anzeigen“ | ein eigener Use Case wäre ein Zusatz-Feature |

Die Use Cases sind von oben nach unten nummeriert (UC-01 bis UC-07). Ausgearbeitet ist der zentrale Ablauf UC-05 „Foto hinzufügen“.