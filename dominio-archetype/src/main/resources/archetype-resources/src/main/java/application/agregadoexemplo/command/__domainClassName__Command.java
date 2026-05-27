package ${package}.application.agregadoexemplo.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Representa a intenção.
 * Usamos um 'record' do Java para garantir a imutabilidade absoluta.
 */
public record ${domainClassName}Command(

    @NotBlank(message = "O param é obrigatório.")
    @Pattern(regexp = "\\d{14}", message = "O param deve conter 14 dígitos numéricos.")
    String param

) {
    // Você pode colocar validações adicionais aqui no construtor compacto do record, se necessário
    public ${domainClassName}Command {
        if (param != null && param.trim().isEmpty()) {
            throw new IllegalArgumentException("param não pode ser vazia.");
        }
    }
}
