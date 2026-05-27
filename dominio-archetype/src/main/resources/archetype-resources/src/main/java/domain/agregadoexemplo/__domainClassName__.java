package ${package}.domain.agregadoexemplo;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// private Email emailContato; // Exemplo de uso do Value Object

/**
 * Agregado Raiz: ${domainClassName}
 * Gerado automaticamente. Implemente as regras de negócio abaixo.
 */
@Entity
@Table(name="${artifactId}")
public class ${domainClassName} {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private UUID id;

    // Construtor protegido: só o pacote domain ou a Factory enxergam
    protected ${domainClassName}(UUID id) {
        this.id = id;
    }

    public void processar() {
        // TODO: Implementar o comportamento principal de ${domainClassName}
        throw new UnsupportedOperationException(
            "⚠️ O domínio '${domainClassName}' foi gerado, mas sua lógica de negócio ainda não foi implementada."
        );
    }

    public void validar() {
        throw new UnsupportedOperationException(
            "⚠️ O método 'validar' de '${domainClassName}' ainda não foi implementado. Implemente as regras de validação aqui."
        );
    }

    public UUID getId() { return id; }

    public void marcarComoProntaParaProcessamento() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'marcarComoProntaParaProcessamento'");
    }
}
