package ${package}.domain.agregadoexemplo;

import java.time.Instant;
import java.util.UUID;

/**
 * Fato que já aconteceu. Leva só o necessário para quem vai ouvir.
 */
public record EventoRealizadoEvent(UUID id, Instant momento) {

    public EventoRealizadoEvent(UUID id) {
        this(id, Instant.now());
    }
}
