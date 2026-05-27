package ${package}.domain.agregadoexemplo;

import ${package}.domain.agregadoexemplo.${domainClassName}Repository;
import ${package}.domain.shared.exception.DomainException;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Serviço de Domínio focado exclusivamente em validar algo.
 * É "Stateless" (não guarda estado/variáveis na classe).
 */
@ApplicationScoped // No Quarkus, é comum (e pragmático) usar CDI até no Domínio.
public class DomainService {

    @Inject
    private ${domainClassName}Repository repository;

    /**
     * Regra de negócio pura que envolve o banco (via interface) e o plano do cliente.
     */
    public void validarAlgo(String param) {

        // 1. O serviço de domínio faz a pergunta ao repositório
        // long registrosFeitos = repository.contarNoMes(param);

        // 2. O serviço de domínio aplica a REGRA DE NEGÓCIO cruzando dados
        // if (registrosFeitos >= plano.getLimiteMensal()) {
        //     throw new DomainException(
        //         String.format("Cota excedida. O limite do plano é %d, e %d registros já foram feitos.",
        //         plano.getLimiteMensal(), registrosFeitos)
        //     );
        // }
    }

}
