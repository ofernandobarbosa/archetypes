package ${package}.infrastructure.grpc;

import ${package}.application.agregadoexemplo.Criar${domainClassName}UseCase;
import ${package}.application.agregadoexemplo.command.${domainClassName}Command;
import io.quarkus.grpc.GrpcService;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Uni;

/** Implementa a interface gerada a partir do .proto. */
@GrpcService
public class ${domainClassName}GrpcService implements ${domainClassName}Service {

    private final Criar${domainClassName}UseCase criar;

    public ${domainClassName}GrpcService(Criar${domainClassName}UseCase criar) {
        this.criar = criar;
    }

    // O caso de uso acessa o banco: não pode rodar na thread de eventos
    @Override
    @Blocking
    public Uni<${domainClassName}Response> enviarDados(${domainClassName}Request request) {
        var id = criar.executar(new ${domainClassName}Command(request.getPayload()));
        return Uni.createFrom().item(
                ${domainClassName}Response.newBuilder().setSucesso(true).setMensagem(id.toString()).build());
    }
}
