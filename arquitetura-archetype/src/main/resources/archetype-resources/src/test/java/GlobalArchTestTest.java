package com.exemplo.arquitetura;

import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalArchTestTest {

    @Test
    void deve_formatar_falha_empty_should_no_padrao_customizado() {
        ArchRule rule = classes()
                .that().resideInAPackage("..application.usecase..")
                .should().haveSimpleNameEndingWith("UseCase")
                .as("Classes em application.usecase devem terminar com 'UseCase'");

        AssertionError reformatted = GlobalArchTest.reformatAssertionError(
                rule,
                new AssertionError(
                        "Rule 'Classes em application.usecase devem terminar com 'UseCase'' failed to check any classes. "
                                + "This means either that no classes have been passed to the rule at all, or that no classes "
                                + "passed to the rule matched the `that()` clause."));

        assertTrue(reformatted.getMessage()
                .startsWith("\nRegra: Classes em application.usecase devem terminar com 'UseCase'"));
        assertTrue(reformatted.getMessage().contains("Prioridade: MEDIUM"));
        assertTrue(reformatted.getMessage()
                .contains("Nenhuma classe do modulo corrente correspondeu ao predicado that() desta regra."));
        assertTrue(reformatted.getMessage().contains(
                "Detalhe tecnico: Rule 'Classes em application.usecase devem terminar com 'UseCase'' failed to check any classes."));
    }

    @Test
    void deve_preservar_outras_assertions_sem_reformatar() {
        ArchRule rule = classes()
                .should().haveSimpleNameEndingWith("UseCase")
                .as("Qualquer classe deve terminar com 'UseCase'");
        AssertionError original = new AssertionError("falha qualquer");

        AssertionError result = GlobalArchTest.reformatAssertionError(rule, original);

        assertSame(original, result);
    }
}
