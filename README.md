# Archetypes DDD para Quarkus

Archetypes Maven e scripts que geram módulos com **Domain-Driven Design em 4 camadas** e as regras que conferem essas camadas a cada teste.

Servem a dois tipos de projeto:

| Modo | Onde cada domínio fica | Quando usar |
| --- | --- | --- |
| `modular` | um módulo Maven em `modules/` | monólito modular, com um módulo que sobe a aplicação |
| `unico` | um pacote em `src/main/java` | projeto com um `pom.xml` só |

O modo é escolhido pelo `pom.xml` da raiz: com `<modules>` é `modular`; sem, é `unico`. Use `--modo` para forçar.

## Requisitos

Bash 4+, `python3`, `mvnw` na raiz do projeto e o BOM do Quarkus em `dependencyManagement`. No modo `modular`, defina também as propriedades `quarkus.platform.group-id` e `quarkus.platform.version`.

## Começar

Crie os atalhos na raiz do seu projeto, trocando `../archetypes` pelo caminho deste repositório:

```bash
ln -s ../archetypes/scripts/gerar-modulo.sh gerar-modulo.sh
ln -s ../archetypes/scripts/remover-modulo.sh remover-modulo.sh
```

Gere primeiro as regras e depois os domínios:

```bash
./gerar-modulo.sh --arch
./gerar-modulo.sh dominio-compras
```

Se o código não usa o `groupId` como pacote, informe o pacote base:

```bash
./gerar-modulo.sh --arch --pacote me.exemplo
./gerar-modulo.sh compras --pacote me.exemplo
```

O script confere tudo antes de escrever, gera em pasta temporária e compila no fim. Se a compilação falhar, ele mostra os erros e termina com código 1.

### Opções

| Opção | Efeito |
| --- | --- |
| `--arch` | gera as regras de arquitetura |
| `--modo modular\|unico` | força o modo |
| `--pacote <pacote>` | pacote base (padrão: `groupId`) |
| `--runner-folder <pasta>` | módulo que sobe a aplicação (padrão: `modules/app`) |
| `--kafka` | inclui exemplo de consumer e producer |
| `--grpc` | inclui exemplo de serviço gRPC |
| `--sem-compilar` | não compila no fim |

### Remover

```bash
./remover-modulo.sh dominio-compras
```

Mostra o que será apagado e pede o nome do módulo para confirmar; `--sim` dispensa a pergunta. Só remove o que está registrado: em `<modules>`, no modo `modular`, ou em `modulos-ddd.txt`, no modo `unico`. Neste último, dependências e arquivos `.proto` ficam.

## As 4 camadas

| Camada | Responsabilidade | Pode usar |
| --- | --- | --- |
| `api` | entrada REST e DTOs | `application`, `domain` |
| `application` | casos de uso e transações | `domain` |
| `domain` | regras, agregados, eventos e interfaces de repositório | nenhuma outra |
| `infrastructure` | banco, mensageria, gRPC e integrações | `application`, `domain` |

O mapeamento JPA (`@Entity`) pode ficar no domínio. Consultas com Panache ficam em `infrastructure/persistence`.

## Regras conferidas

| Regra | O que impede |
| --- | --- |
| `isolamento_dominio` | `domain` usar `api`, `application` ou `infrastructure` |
| `dominio_sem_framework` | `domain` usar `io.quarkus` ou `jakarta.ws.rs` |
| `isolamento_application` | `application` usar `api` ou `infrastructure` |
| `isolamento_api` | `api` usar `infrastructure` |
| `repositorios_sao_interfaces` | classe `*Repository` no domínio |
| `nome_dos_casos_de_uso` | bean de `application` sem sufixo `UseCase` ou `Handler` |
| `casos_de_uso_na_application` | `*UseCase` fora de `application` |
| `recursos_rest_na_api` | `@Path` fora de `api` |

**Modo `modular`:** as regras ficam em `modules/arch-check` e valem para todo pacote logo abaixo do pacote base, em cada módulo que tem `arch-check` como dependência de teste. O gerador adiciona essa dependência nos módulos novos; nos antigos, ele avisa.

**Modo `unico`:** as regras ficam em `src/test/java/<pacote>/arquitetura` e valem só para os pacotes de `src/test/resources/arquitetura/modulos-ddd.txt`. Assim, o código antigo não quebra o projeto. O gerador inclui os pacotes novos; para adotar as camadas em um pacote antigo, acrescente a linha.

## Manutenção

```bash
scripts/testar.sh            # os dois modos
scripts/testar.sh unico      # só um
QUARKUS=3.35.1 JAVA=21 scripts/testar.sh
```

O teste cria dois projetos descartáveis, gera módulos com e sem Kafka e gRPC, monta a aplicação e planta uma violação para cada regra. Ao criar uma regra em `RegrasDddBase`, acrescente a violação dela em `scripts/testar.sh`.

```text
archetypes/
├── arquitetura-archetype/   regras ArchUnit
├── dominio-archetype/       módulo de 4 camadas
└── scripts/
    ├── gerar-modulo.sh
    ├── remover-modulo.sh
    ├── testar.sh
    ├── comum.sh             funções dos scripts
    └── pom.py               leitura e alteração do pom.xml
```
