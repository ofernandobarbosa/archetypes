package ${package}.application.agregadoexemplo;

import ${package}.application.agregadoexemplo.command.${domainClassName}Command;
import ${package}.domain.agregadoexemplo.${domainClassName};
import ${package}.domain.agregadoexemplo.${domainClassName}Factory;
import ${package}.domain.agregadoexemplo.${domainClassName}Repository;
import ${package}.domain.agregadoexemplo.EventoRealizadoEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.UUID;

/**
 * Coordena a criação do agregado. Não decide regra de negócio: pergunta ao domínio.
 */
@ApplicationScoped
public class Criar${domainClassName}UseCase {

    // A porta (interface) do domínio, e não a implementação com Panache
    private final ${domainClassName}Repository repositorio;
    private final Event<EventoRealizadoEvent> eventos;

    @Inject
    public Criar${domainClassName}UseCase(${domainClassName}Repository repositorio, Event<EventoRealizadoEvent> eventos) {
        this.repositorio = repositorio;
        this.eventos = eventos;
    }

    @Transactional
    public UUID executar(${domainClassName}Command comando) {
        ${domainClassName} agregado = ${domainClassName}Factory.criarNovo(comando.param());
        repositorio.salvar(agregado);
        // Quem precisar reagir observa o evento; o caso de uso não conhece os ouvintes
        eventos.fire(new EventoRealizadoEvent(agregado.getId()));
        return agregado.getId();
    }
}
