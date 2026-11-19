package de.dhbw.photoalbum.application.usecase;

import java.util.Objects;

/**
 * Rückgabe jedes Use Cases an die Oberfläche (ADR-003). Die Oberfläche muss dadurch keine Domänen-Exceptions
 * kennen. Jedes Ergebnis gehört zu genau einer Anforderung:
 * <ul>
 *   <li>{@code ok} – Aktion ausgeführt</li>
 *   <li>{@code warning(Grund)} – Aktion ausgeführt, aber nicht vollständig (NFA-04, AK-09.3, AK-10.3)</li>
 *   <li>{@code error(Grund)} – Aktion abgelehnt oder Speichern gescheitert; gespeicherter Stand unverändert (NFA-02)</li>
 * </ul>
 */
public sealed interface Result<T> permits Result.Ok, Result.Warning, Result.Error {

    static <T> Result<T> ok(T value) {
        return new Ok<>(value);
    }

    static <T> Result<T> warning(Reason reason) {
        return new Warning<>(reason);
    }

    static <T> Result<T> error(Reason reason) {
        return new Error<>(reason);
    }

    default boolean isOk() {
        return this instanceof Ok<T>;
    }

    record Ok<T>(T value) implements Result<T> {
    }

    record Warning<T>(Reason reason) implements Result<T> {
        public Warning {
            Objects.requireNonNull(reason, "reason");
        }
    }

    record Error<T>(Reason reason) implements Result<T> {
        public Error {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
