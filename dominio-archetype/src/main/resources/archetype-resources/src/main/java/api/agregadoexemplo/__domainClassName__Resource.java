package ${package}.api.agregadoexemplo;

import ${package}.api.agregadoexemplo.dto.${domainClassName}DTO;
import ${package}.application.agregadoexemplo.Criar${domainClassName}UseCase;
import ${package}.application.agregadoexemplo.command.${domainClassName}Command;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Camada de API: recebe o pedido HTTP, chama o caso de uso e monta a resposta.
 */
@Path("/v1/${artifactId}")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ${domainClassName}Resource {

    private final Criar${domainClassName}UseCase criar;

    @Inject
    public ${domainClassName}Resource(Criar${domainClassName}UseCase criar) {
        this.criar = criar;
    }

    @POST
    public Response criar(@NotNull @Valid ${domainClassName}DTO dto) {
        var id = criar.executar(new ${domainClassName}Command(dto.param()));
        return Response.status(Response.Status.CREATED).entity(id).build();
    }
}
