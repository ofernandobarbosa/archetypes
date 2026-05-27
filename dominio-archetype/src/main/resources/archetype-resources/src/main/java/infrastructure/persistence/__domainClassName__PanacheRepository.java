package ${package}.infrastructure.persistence;

import ${package}.domain.agregadoexemplo.${domainClassName}Repository;
import ${package}.domain.agregadoexemplo.${domainClassName};
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ${domainClassName}PanacheRepository implements ${domainClassName}Repository, PanacheRepository<${domainClassName}> {

    @Override
    public void salvar(${domainClassName} domain) {
        throw new UnsupportedOperationException(
                "❌ ERRO: A implementação de '${domainClassName}Repository.salvar' precisa ser implementada no módulo ${domainClassName}.");
    }
}
