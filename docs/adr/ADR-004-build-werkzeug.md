# ADR-004: Build mit Maven und Maven Wrapper

**Status:** akzeptiert · 2026-12-01

**Kontext**
Die Projektbeschreibung verlangt Java 21, JUnit 5 und eine CI (Projektbeschreibung 6); JaCoCo liefert den Coverage-Report, der in Block 6 ausgewertet wird. Der Build muss auf jedem Rechner im Team und in der CI mit einem Befehl aus einem frischen Clone grün laufen. Maven und Gradle erfüllen beide alle Anforderungen; die Kursfolien empfehlen Maven, wenn im Team keine Gradle-Erfahrung vorhanden ist.

**Entscheidung**
Maven mit Maven Wrapper (`./mvnw`). Die Maven-Version ist in `.mvn/wrapper/maven-wrapper.properties` festgeschrieben, Java 21 über `maven.compiler.release` in der pom.xml. Alle Versionen sind fest, ohne Ranges.

| Dependency / Plugin | Version | Grund |
|---|---|---|
| javafx-controls | 21.0.5 | Oberfläche mit JavaFX (Teamentscheidung #12) |
| junit-jupiter (Scope test) | 5.11.4 | Testframework laut Projektbeschreibung; nur im Test-Scope, landet nicht im Artefakt |
| maven-compiler-plugin | 3.13.0 | kompiliert mit `release 21`, auch wenn lokal ein neueres JDK installiert ist |
| maven-surefire-plugin | 3.5.2 | führt die JUnit-5-Tests im Build aus; ein roter Test bricht den Build |
| jacoco-maven-plugin | 0.8.14 | Coverage-Report in der verify-Phase (`target/site/jacoco/`), in der CI als Artefakt `jacoco-report`; ausgewertet in Block 6. 0.8.14 statt älterer Versionen, weil sie auch mit einem lokal installierten JDK 25 ohne Fehlermeldungen läuft |
| javafx-maven-plugin | 0.0.8 | Start der App mit `./mvnw javafx:run` |

Jede weitere Dependency braucht einen eigenen Eintrag in einem ADR.

**Alternativen (verworfen)**
- Gradle (Kotlin DSL) – gleichwertig, aber mehr Gestaltungsspielraum und damit mehr Fehlerquellen für ein Team ohne Gradle-Erfahrung.
- Maven ohne Wrapper – der Build hinge von der lokal installierten Maven-Version ab und wäre nicht reproduzierbar.

**Konsequenzen**
+ ein Befehl (`./mvnw verify`) lokal und in der CI; jede IDE versteht Maven · + über den Wrapper sind auch die Standard-Plugins festgelegt · − `mvnw` muss mit LF-Zeilenenden und Ausführungsrecht eingecheckt sein (`.gitattributes`, `git update-index --chmod=+x mvnw`) · − Updates von Plugins und Dependencies sind bewusste Handarbeit
