package ${package};

import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.lang.ArchRule;
import java.util.Arrays;

/**
 * Regras das 4 camadas. Cada módulo é um pacote com api, application, domain e infrastructure:
 *
 * <pre>
 *   api            -> application, domain
 *   application    -> domain
 *   domain         -> ninguém
 *   infrastructure -> application, domain
 * </pre>
 *
 * <p>As regras olham a camada e o nome da classe, em qualquer subpacote. {@code modulos} aceita os curingas do
 * ArchUnit, como {@code com.exemplo.*}.
 */
public final class RegrasDddBase {

    /** Restringe as camadas proibidas ao projeto: bibliotecas também têm pacotes chamados api. */
    private static final String BASE = "${pacoteBase}";

    private RegrasDddBase() {
    }

    public static ArchRule isolamentoDoDominio(String... modulos) {
        return noClasses().that().resideInAnyPackage(camada("domain", modulos))
                .should().dependOnClassesThat().resideInAnyPackage(
                        BASE + "..api..", BASE + "..application..", BASE + "..infrastructure..")
                .as("Domínio não depende de api, application nem infrastructure");
    }

    /** O mapeamento JPA é aceito no domínio; consulta com Panache e HTTP, não. */
    public static ArchRule dominioSemFramework(String... modulos) {
        return noClasses().that().resideInAnyPackage(camada("domain", modulos))
                .should().dependOnClassesThat().resideInAnyPackage("io.quarkus..", "jakarta.ws.rs..")
                .as("Domínio não usa Quarkus, Panache nem HTTP");
    }

    public static ArchRule isolamentoDaApplication(String... modulos) {
        return noClasses().that().resideInAnyPackage(camada("application", modulos))
                .should().dependOnClassesThat().resideInAnyPackage(BASE + "..api..", BASE + "..infrastructure..")
                .as("Application não depende de api nem infrastructure");
    }

    public static ArchRule isolamentoDaApi(String... modulos) {
        return noClasses().that().resideInAnyPackage(camada("api", modulos))
                .should().dependOnClassesThat().resideInAnyPackage(BASE + "..infrastructure..")
                .as("Api não depende de infrastructure");
    }

    public static ArchRule repositoriosSaoInterfaces(String... modulos) {
        return classes().that().resideInAnyPackage(camada("domain", modulos))
                .and().haveSimpleNameEndingWith("Repository")
                .should().beInterfaces()
                .as("Repositório no domínio é interface; a implementação fica em infrastructure");
    }

    public static ArchRule nomeDosCasosDeUso(String... modulos) {
        return classes().that().resideInAnyPackage(camada("application", modulos))
                .and(annotatedWith("jakarta.enterprise.context.ApplicationScoped")
                        .or(annotatedWith("jakarta.enterprise.context.RequestScoped"))
                        .or(annotatedWith("jakarta.enterprise.context.Dependent"))
                        .or(annotatedWith("jakarta.inject.Singleton")))
                .should().haveSimpleNameEndingWith("UseCase")
                .orShould().haveSimpleNameEndingWith("Handler")
                .as("Bean de application termina com UseCase ou Handler");
    }

    public static ArchRule casosDeUsoNaApplication(String... modulos) {
        return classes().that().resideInAnyPackage(dentro(modulos)).and().haveSimpleNameEndingWith("UseCase")
                .should().resideInAnyPackage(camada("application", modulos))
                .as("Caso de uso fica em application");
    }

    public static ArchRule recursosRestNaApi(String... modulos) {
        return classes().that().resideInAnyPackage(dentro(modulos)).and().areAnnotatedWith("jakarta.ws.rs.Path")
                .should().resideInAnyPackage(camada("api", modulos))
                .as("Classe com @Path fica em api");
    }

    private static String[] dentro(String... modulos) {
        return Arrays.stream(modulos).map(modulo -> modulo + "..").toArray(String[]::new);
    }

    private static String[] camada(String nome, String... modulos) {
        return Arrays.stream(modulos).map(modulo -> modulo + "." + nome + "..").toArray(String[]::new);
    }
}
