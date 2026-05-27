package ${package}.infrastructure.messaging.consumer;

import ${package}.application.agregadoexemplo.Criar${domainClassName}UseCase;
import ${package}.application.agregadoexemplo.command.${domainClassName}Command;
import ${package}.domain.agregadoexemplo.${domainClassName};
import io.vertx.core.impl.logging.Logger;
import io.vertx.core.impl.logging.LoggerFactory;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.reactive.messaging.Incoming;

@ApplicationScoped
public class ${domainClassName}Consumer {

    private static final Logger log = LoggerFactory.getLogger(${domainClassName}.class);

    @Inject
    private Criar${domainClassName}UseCase criar${domainClassName}UseCase;

    /**
     * Ouve um tópico do Kafka configurado no application.properties.
     * Ex: mp.messaging.incoming.${artifactId}-in.topic=topico-${artifactId}
     */
    @Incoming("${artifactId}-in")
    public void consumirEvento(${domainClassName}MensagemInbound dtoMensagem) {
        log.info("Recebida mensagem: {}" + dtoMensagem.getParam());

        try {
            // 1. Tradução (Mapping)
            // Converte o formato sujo/externo da fila para um Comando/DTO limpo que a Aplicação entende.
            ${domainClassName}Command comando = new ${domainClassName}Command(dtoMensagem.getParam());

            // 2. Delegação
            // Passa a bola para a camada de Application, onde a orquestração acontece.
            criar${domainClassName}UseCase.executar(comando);

        } catch (Exception e) {
            // 3. Tratamento de Erros de Infraestrutura
            // Aqui você decide o que fazer se der erro.
            // Vai jogar para uma DLQ (Dead Letter Queue)? Vai logar e descartar?
            log.error("Erro ao processar mensagem do Kafka: {}" + e.getMessage(), e);

            // Lançar a exceção fará o Kafka dar NACK na mensagem (dependendo da sua configuração)
            throw e;
        }
    }
}

// Classe auxiliar apenas para mapear o JSON que vem do Kafka (pode ficar no mesmo pacote ou em um subpacote de DTOs de infra)
class ${domainClassName}MensagemInbound {
    private String param;
    // getters e setters...
    String getParam() {
        return this.param;
    }

}
