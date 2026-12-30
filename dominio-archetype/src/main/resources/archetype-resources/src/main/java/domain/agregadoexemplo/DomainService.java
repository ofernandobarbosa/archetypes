package ${package}.domain.agregadoexemplo;

import ${package}.domain.shared.exception.DomainException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Regra de negócio que não cabe em um agregado só. Não guarda estado.
 */
@ApplicationScoped
public class DomainService {

    private final ${domainClassName}Repository repositorio;

    @Inject
    public DomainService(${domainClassName}Repository repositorio) {
        this.repositorio = repositorio;
    }

    /** Exemplo: a pergunta vai ao repositório, e a decisão fica aqui. */
    public void validarLimite(String param, long limite) {
        if (repositorio.contarPorParam(param) >= limite) {
            throw new DomainException("Limite de " + limite + " atingido.");
        }
    }
}
