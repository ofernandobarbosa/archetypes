package ${package}.infrastructure.messaging.producer;

import ${package}.domain.agregadoexemplo.EventoRealizadoEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

/** Publica o evento de domínio no Kafka, só depois que a transação foi gravada. */
@ApplicationScoped
public class ${domainClassName}Producer {

    private final Emitter<String> emissor;

    @Inject
    public ${domainClassName}Producer(@Channel("${artifactId}-out") Emitter<String> emissor) {
        this.emissor = emissor;
    }

    void publicar(@Observes(during = TransactionPhase.AFTER_SUCCESS) EventoRealizadoEvent evento) {
        emissor.send(evento.id().toString());
    }
}
