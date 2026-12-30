package ${package}.infrastructure.persistence;

import ${package}.domain.agregadoexemplo.${domainClassName};
import ${package}.domain.agregadoexemplo.${domainClassName}Repository;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

@ApplicationScoped
public class ${domainClassName}PanacheRepository
        implements ${domainClassName}Repository, PanacheRepositoryBase<${domainClassName}, UUID> {

    @Override
    public void salvar(${domainClassName} agregado) {
        persist(agregado);
    }

    @Override
    public long contarPorParam(String param) {
        return count("param", param);
    }
}
