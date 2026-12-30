#[[#]]# ${artifactId}

Módulo de bounded context de ${parentArtifactId}.

Este módulo deve proteger o coração do negócio usando DDD Tático e a **Arquitetura em Camadas (Layered Architecture)** adotada no projeto. A prioridade é modelar o domínio com clareza e manter detalhes técnicos, como banco de dados, mensageria e integrações HTTP, restritos às camadas externas de infraestrutura e apresentação.

Referência conceitual: [DDD Tactical Design](https://blog.damavis.com/en/ddd-tactical-design/).

#[[##]]# Objetivo do módulo

- Representar um bounded context com linguagem ubíqua própria.
- Concentrar regras de negócio estritamente na camada de domínio.
- Expor fluxos de orquestração (Casos de Uso) pela camada de aplicação.
- Integrar com banco de dados, Kafka, REST ou gRPC através da infraestrutura, guiado por Inversão de Dependência.
- Publicar eventos de domínio quando algo relevante para o negócio já aconteceu.

#[[##]]# Regras deste repositório

- Módulos de negócio não dependem uns dos outros diretamente.
- A comunicação entre bounded contexts acontece por eventos ou contratos compartilhados.
- Este módulo encapsula apenas um contexto de negócio; outro módulo sobe a aplicação Quarkus.
- As dependências entre camadas são conferidas pelos testes de arquitetura do projeto (`arch-check`).

#[[###]]# application.properties do módulo

As configurações exclusivas para o módulo estão declaradas no arquivo [microprofile-config.properties](src/main/resources/META-INF/microprofile-config.properties).

#[[##]]# Como modelar o domínio

#[[###]]# 1. Entities

Use entities para objetos com identidade própria e ciclo de vida. A identidade continua existindo mesmo quando atributos mudam.

Exemplos comuns: solicitacao, processamento, lote, documento fiscal, tentativa de envio.

Diretrizes:

- Mantenha comportamento junto do estado, em vez de espalhar regra de negócio em services ou handlers.
- Evite expor mutações genéricas (setters); prefira métodos com intenção de negócio.
- **Abordagem Pragmática:** É permitido o uso de anotações do JPA (`@Entity`, `@Table`, `@Id`) diretamente nestas classes de domínio para usufruir da produtividade do Quarkus Panache, evitando a criação de entidades espelho na infraestrutura.

#[[###]]# 2. Value Objects

Use value objects para conceitos definidos apenas por valor, sem identidade própria.

Exemplos comuns: chave de acesso, periodo, protocolo, status, motivo, intervalo de consulta.

Diretrizes:

- Trate-os como imutáveis (utilize `records` do Java sempre que possível).
- Concentre validações e regras de formato neles.
- Compare por valor, não por identidade.

#[[###]]# 3. Aggregates

Organize entities e value objects em aggregates quando precisarem manter invariantes juntos. O aggregate root é a única porta de entrada para alterar o estado interno do agregado.

Diretrizes:

- Escolha um aggregate root claro para cada conjunto de invariantes.
- Aplique validações de consistência dentro do aggregate root.
- Persista e recupere o aggregate como unidade pelo repositório.
- Evite permitir que código externo altere entidades internas diretamente.

#[[###]]# 4. Domain Services

Use domain services quando a regra de negócio não pertence naturalmente a uma única entity ou value object.

Diretrizes:

- Mantenha services focados em comportamento de domínio, não em orquestração técnica.
- Se a regra depende do estado de um aggregate, prefira que a decisão final continue no próprio aggregate.
- Não transforme o service em um depósito de lógica que deveria estar no modelo.

#[[###]]# 5. Repositories

Repositories são portas (interfaces) do domínio para recuperar e persistir aggregates.

Diretrizes:

- Declare interfaces em `domain/<feature>`.
- Implemente os detalhes técnicos em `infrastructure/persistence`.
- **Abordagem Pragmática:** A classe de infraestrutura deve implementar a interface do seu domínio e, simultaneamente, assinar o `PanacheRepositoryBase<SuaEntidade, UUID>`.

#[[###]]# 6. Factories

Use factories quando a criação de um aggregate exigir combinação de vários objetos, validações de montagem ou inicialização consistente.

Diretrizes:

- Use factory apenas quando o construtor ou método de fábrica do aggregate não for suficiente.
- Centralize pré-condições de criação que precisem ser repetidas.
- Prefira manter a criação simples dentro do próprio aggregate quando não houver complexidade real.

#[[###]]# 7. Domain Events

Publique domain events para fatos de negócio relevantes que já ocorreram.

Diretrizes:

- Nomeie eventos no passado, refletindo algo concluído.
- Inclua apenas os dados necessários para consumidores entenderem o fato ocorrido.
- Dispare eventos em memória (via CDI) e use adapters de infraestrutura para transformar o evento em integração externa (Kafka) quando necessário.

#[[##]]# Camadas do módulo e "Package by Feature"

O projeto aplica DDD Tático com **Arquitetura em Camadas**, organizada de forma coesa por funcionalidade (*Feature*). Em termos práticos, distribua responsabilidades assim:

| Camada | Responsabilidade | Onde fica no módulo |
| --- | --- | --- |
| **API / Presentation** | Contratos de entrada web, proteção de borda, DTOs e recursos JAX-RS. | `api/<feature>`, `api/<feature>/dto` |
| **Aplicação** | Orquestração do fluxo, Comandos (inputs), abertura de Casos de Uso e transações. | `application/<feature>`, `application/<feature>/command` |
| **Domínio** | O coração: regras de negócio, invariantes, estados e eventos. | `domain/<feature>`, `domain/shared` |
| **Infraestrutura** | Persistência, mensageria e gRPC. Implementa os detalhes técnicos e as interfaces do domínio. | `infrastructure/persistence`, `infrastructure/messaging`, `infrastructure/grpc` |

A camada de aplicação coordena o caso de uso, mas **não deve** concentrar regra de negócio. O domínio decide. A infraestrutura implementa detalhes técnicos isolados. A API expõe os contratos REST da borda.

#[[##]]# Estrutura sugerida

```text
${package}/
├─ api/<feature>/              ← recursos JAX-RS, os únicos com @Path
│  └─ dto/                     ← entrada e saída, sem regra de negócio
├─ application/<feature>/      ← casos de uso (terminam com UseCase, com @Transactional) e handlers
│  └─ command/                 ← intenção de quem chama, em records
├─ domain/
│  ├─ <feature>/               ← agregados (com @Entity), eventos, serviços, factories
│  │                             e interfaces de repositório
│  └─ shared/                  ← exceções e objetos de valor comuns
└─ infrastructure/
   ├─ persistence/             ← implementação dos repositórios com Panache
   ├─ messaging/               ← consumer e producer (com --kafka)
   └─ grpc/                    ← serviços e clientes gRPC (com --grpc)
```
