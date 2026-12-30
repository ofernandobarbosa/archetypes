package ${package}.domain.agregadoexemplo;

/** Porta de persistência. A implementação fica em infrastructure/persistence. */
public interface ${domainClassName}Repository {

    void salvar(${domainClassName} agregado);

    long contarPorParam(String param);
}
