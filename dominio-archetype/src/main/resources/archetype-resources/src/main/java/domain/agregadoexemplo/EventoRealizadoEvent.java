package ${package}.domain.agregadoexemplo;

import java.time.LocalDateTime;

/**
 * Representa o FATO de que uma fato aconteceu.
 * Contém apenas os dados essenciais para quem for ouvir essa fofoca do sistema.
 */
public record EventoRealizadoEvent(
    String param,
    LocalDateTime momento
) {
    // Pode ter um construtor de conveniência para preencher a data automaticamente
    public EventoRealizadoEvent(String param) {
        this(param, LocalDateTime.now());
    }
}
