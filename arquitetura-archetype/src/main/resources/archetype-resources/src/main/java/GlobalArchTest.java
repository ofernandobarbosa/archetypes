package ${package};

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Confere as camadas de todo o código em {@code ${pacoteBase}} visível para o módulo que roda o teste. */
@AnalyzeClasses(packages = "${pacoteBase}", importOptions = ImportOption.DoNotIncludeTests.class)
public class GlobalArchTest {

    private static final String[] MODULOS = ModulosDdd.ler();

    @ArchTest
    static final ArchRule isolamento_dominio = RegrasDddBase.isolamentoDoDominio(MODULOS);

    @ArchTest
    static final ArchRule dominio_sem_framework = RegrasDddBase.dominioSemFramework(MODULOS);

    @ArchTest
    static final ArchRule isolamento_application = RegrasDddBase.isolamentoDaApplication(MODULOS);

    @ArchTest
    static final ArchRule isolamento_api = RegrasDddBase.isolamentoDaApi(MODULOS);

    @ArchTest
    static final ArchRule repositorios_sao_interfaces = RegrasDddBase.repositoriosSaoInterfaces(MODULOS);

    @ArchTest
    static final ArchRule nome_dos_casos_de_uso = RegrasDddBase.nomeDosCasosDeUso(MODULOS);

    @ArchTest
    static final ArchRule casos_de_uso_na_application = RegrasDddBase.casosDeUsoNaApplication(MODULOS);

    @ArchTest
    static final ArchRule recursos_rest_na_api = RegrasDddBase.recursosRestNaApi(MODULOS);

    /** Um nome errado na lista deixaria o módulo sem conferência, e as outras regras passariam. */
    @ArchTest
    static void pacotes_listados_existem(JavaClasses classes) {
        if (!ModulosDdd.temLista()) {
            return;
        }
        for (String modulo : MODULOS) {
            if (classes.stream().noneMatch(classe -> classe.getPackageName().startsWith(modulo + "."))) {
                throw new AssertionError("Nenhuma classe em '" + modulo + "'. Corrija arquitetura/modulos-ddd.txt.");
            }
        }
    }
}
