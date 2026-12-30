package ${package}.domain.agregadoexemplo;

import java.util.UUID;

/**
 * Cria o agregado já com identidade e estado inicial válidos.
 */
public final class ${domainClassName}Factory {

    private ${domainClassName}Factory() {
    }

    public static ${domainClassName} criarNovo(String param) {
        return new ${domainClassName}(UUID.randomUUID(), param);
    }
}
