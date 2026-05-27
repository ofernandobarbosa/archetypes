package ${package}.application.agregadoexemplo;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import ${package}.application.agregadoexemplo.command.${domainClassName}Command;
import ${package}.domain.agregadoexemplo.${domainClassName};
import ${package}.domain.agregadoexemplo.${domainClassName}Factory;
import ${package}.domain.agregadoexemplo.${domainClassName}Repository;
import ${package}.domain.agregadoexemplo.EventoRealizadoEvent;
import jakarta.enterprise.event.Event;

@ApplicationScoped
public class Criar${domainClassName}UseCase{

    // Injetamos a PORTA (interface) do domínio, e não a implementação JPA/Panache
    @Inject
    private ${domainClassName}Repository ${domainClassName}Repository;

    // Injetamos o publicador de eventos do Quarkus
    @Inject
    Event<EventoRealizadoEvent> eventoPublicador;

    /**
     * Orquestra o caso de uso de criação de um registro.
     * O @Transactional garante o commit se tudo der certo ou rollback se falhar.
     */
    @Transactional
    public void executar(${domainClassName}Command comando) {

        // 1. Validação de Regra de Fluxo (Coordenação)
        // O UseCase pergunta ao repositório se esse registro já existe para evitar duplicidade.
        // boolean jaExiste = repository.existe(comando.param());
        // if (jaExiste) {
        //     throw new IllegalStateException("Já existe um registro com este param.");
        // }

        // 2. Criação do Agregado através da Factory (ou construtor rico)
        // Passamos os dados brutos do comando para que o domínio se autovalide
        ${domainClassName} ${domainClassName} = ${domainClassName}Factory.criarNovo(
            comando.param()
        );

        // 3. Execução da Lógica de Negócio (Se houver comportamento inicial)
        // O UseCase não altera os campos diretamente, ele manda o domínio agir!
        ${domainClassName}.marcarComoProntaParaProcessamento();

        // 4. Persistência através da Porta
        // O Quarkus se encarregará de injetar o adaptador Panache que salva fisicamente.
        ${domainClassName}Repository.salvar(${domainClassName});

        // (Opcional) 5. Publicação de Eventos
        // O caso de uso grita para o sistema: "Galera, criei um registro!"
        // Ele não sabe quem vai ouvir, e nem se importa.
        eventoPublicador.fire(new EventoRealizadoEvent("param"));
    }
}
