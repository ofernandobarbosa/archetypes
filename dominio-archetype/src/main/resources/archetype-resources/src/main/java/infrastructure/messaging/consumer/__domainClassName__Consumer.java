package ${package}.infrastructure.messaging.consumer;

import ${package}.application.agregadoexemplo.Criar${domainClassName}UseCase;
import ${package}.application.agregadoexemplo.command.${domainClassName}Command;
import io.smallrye.common.annotation.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Incoming;

/**
 * Traduz a mensagem externa para um comando. Uma exceção aqui recusa a mensagem, e o canal decide o que fazer.
 */
@ApplicationScoped
public class ${domainClassName}Consumer {

    private final Criar${domainClassName}UseCase criar;

    @Inject
    public ${domainClassName}Consumer(Criar${domainClassName}UseCase criar) {
        this.criar = criar;
    }

    @Incoming("${artifactId}-in")
    @Blocking
    public void consumir(String mensagem) {
        criar.executar(new ${domainClassName}Command(mensagem));
    }
}
