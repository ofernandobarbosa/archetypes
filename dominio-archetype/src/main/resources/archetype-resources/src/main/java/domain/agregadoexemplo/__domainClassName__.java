#set( $tabela = $artifactId.replace("-", "_") )
package ${package}.domain.agregadoexemplo;

import ${package}.domain.shared.exception.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Agregado raiz: ${domainClassName}. As mudanças de estado passam por métodos com nome de negócio.
 * O mapeamento JPA fica aqui; as consultas ficam em infrastructure/persistence.
 */
@Entity
@Table(name = "${tabela}")
public class ${domainClassName} {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String param;

    /** Exigido pelo JPA. */
    protected ${domainClassName}() {
    }

    ${domainClassName}(UUID id, String param) {
        if (param == null || param.isBlank()) {
            throw new DomainException("Informe o param.");
        }
        this.id = id;
        this.param = param.strip();
    }

    public UUID getId() {
        return id;
    }

    public String getParam() {
        return param;
    }
}
