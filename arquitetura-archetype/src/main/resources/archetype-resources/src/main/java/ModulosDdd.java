package ${package};

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Pacotes conferidos pelas regras. Com {@code arquitetura/modulos-ddd.txt}, só os listados: o código antigo fica de
 * fora até ser incluído. Sem o arquivo, todo pacote logo abaixo do pacote base.
 */
final class ModulosDdd {

    private static final String LISTA = "/arquitetura/modulos-ddd.txt";

    private ModulosDdd() {
    }

    static boolean temLista() {
        return ModulosDdd.class.getResource(LISTA) != null;
    }

    static String[] ler() {
        if (!temLista()) {
            return new String[] {"${pacoteBase}.*"};
        }
        try (InputStream lista = ModulosDdd.class.getResourceAsStream(LISTA)) {
            return new String(lista.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .map(String::strip)
                    .filter(linha -> !linha.isEmpty() && linha.charAt(0) != '#')
                    .toArray(String[]::new);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
