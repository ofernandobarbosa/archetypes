#!/bin/bash
# Testa os archetypes e os scripts em dois projetos descartáveis, um por modo, em paralelo.
# Uso: scripts/testar.sh [modular|unico]
# Os projetos ficam na pasta temporária informada no início, para consulta.
set -euo pipefail

FERRAMENTAS="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
QUARKUS="${QUARKUS:-4.0.1}" JAVA="${JAVA:-25}"
PASTA="$(mktemp -d)"
echo "Projetos de teste em $PASTA"

falhou() { echo "❌ [$MODO] $1"; exit 1; }
passou() { echo "✅ [$MODO] $1"; }
gerar() { bash "$FERRAMENTAS/scripts/gerar-modulo.sh" --pacote com.exemplo "$@"; }
remover() { bash "$FERRAMENTAS/scripts/remover-modulo.sh" --pacote com.exemplo "$@"; }
recusa() {
  if "${@:2}" > recusa.log 2>&1 < /dev/null; then falhou "deveria recusar: $1"; fi
  grep -q "❌ Erro" recusa.log || falhou "recusou sem explicar: $1"
  passou "recusa $1"
}

DEPENDENCIAS='
    <dependency><groupId>io.quarkus</groupId><artifactId>quarkus-rest-jackson</artifactId></dependency>
    <dependency><groupId>io.quarkus</groupId><artifactId>quarkus-hibernate-orm-panache</artifactId></dependency>
    <dependency><groupId>io.quarkus</groupId><artifactId>quarkus-jdbc-postgresql</artifactId></dependency>'
PLUGIN_QUARKUS='<plugin><groupId>${quarkus.platform.group-id}</groupId><artifactId>quarkus-maven-plugin</artifactId>
        <version>${quarkus.platform.version}</version><extensions>true</extensions>
        <executions><execution><goals><goal>build</goal><goal>generate-code</goal></goals></execution></executions></plugin>'

criar_projeto() {
  local empacotamento="$1" miolo="$2" plugins="$3"
  cp "$FERRAMENTAS/mvnw" .
  cp -R "$FERRAMENTAS/.mvn" .
  cat > pom.xml << POM
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>br.com.exemplo</groupId>
  <artifactId>teste</artifactId>
  <version>1.0.0-SNAPSHOT</version>
  <packaging>$empacotamento</packaging>
$miolo
  <properties>
    <maven.compiler.release>$JAVA</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <quarkus.platform.group-id>io.quarkus.platform</quarkus.platform.group-id>
    <quarkus.platform.version>$QUARKUS</quarkus.platform.version>
  </properties>
  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>\${quarkus.platform.group-id}</groupId>
        <artifactId>quarkus-bom</artifactId>
        <version>\${quarkus.platform.version}</version>
        <type>pom</type>
        <scope>import</scope>
      </dependency>
    </dependencies>
  </dependencyManagement>
  <build>
    <plugins>
      $plugins
      <plugin>
        <artifactId>maven-surefire-plugin</artifactId>
        <version>3.5.6</version>
      </plugin>
    </plugins>
  </build>
</project>
POM
}

# Uma linha por violação: regra que tem de falhar | camada | classe | código
VIOLACOES='isolamento_dominio|domain|VazaApplication|class VazaApplication { com.exemplo.compras.application.agregadoexemplo.CriarComprasUseCase x; }
isolamento_dominio|domain|VazaInfra|class VazaInfra { com.exemplo.compras.infrastructure.persistence.ComprasPanacheRepository x; }
dominio_sem_framework|domain|Ativo|class Ativo extends io.quarkus.hibernate.orm.panache.PanacheEntityBase { }
isolamento_application|application|VazaBanco|class VazaBanco { com.exemplo.compras.infrastructure.persistence.ComprasPanacheRepository x; }
isolamento_api|api|PulaCaso|class PulaCaso { com.exemplo.compras.infrastructure.persistence.ComprasPanacheRepository x; }
repositorios_sao_interfaces|domain|ClasseRepository|class ClasseRepository { }
nome_dos_casos_de_uso|application|SemSufixo|@jakarta.enterprise.context.ApplicationScoped class SemSufixo { }
casos_de_uso_na_application|domain|PerdidoUseCase|class PerdidoUseCase { }
recursos_rest_na_api|infrastructure|Perdido|@jakarta.ws.rs.Path("/x") class Perdido { }'

testar_violacoes() {
  local fontes="$1" relatorios="$2" regra camada classe codigo
  ./mvnw -q test > limpo.log 2>&1 || { tail -40 limpo.log; falhou "o módulo recém-gerado não passa nas regras"; }
  grep -qs "GlobalArchTest" "$relatorios"/*.txt || falhou "as regras não rodaram"
  passou "módulo novo passa nas regras"
  while IFS='|' read -r regra camada classe codigo; do
    mkdir -p "$fontes/$camada/violacao"
    echo "package com.exemplo.compras.$camada.violacao; $codigo" > "$fontes/$camada/violacao/$classe.java"
  done <<< "$VIOLACOES"
  if ./mvnw -q test > violacoes.log 2>&1; then falhou "as violações passaram"; fi
  while IFS='|' read -r regra camada classe codigo; do
    grep -h -A12 "GlobalArchTest.$regra" "$relatorios"/*.txt > trecho.log || falhou "$regra não falhou"
    grep -q "$classe" trecho.log || falhou "$regra não detectou $classe em $camada"
    passou "$regra detecta $classe em $camada"
  done <<< "$VIOLACOES"
  grep -qh "Regra:" "$relatorios"/*.txt || falhou "a mensagem de falha não usa o formato do projeto"
}

testar_modular() {
  mkdir -p modules/app/src/main/resources src
  criar_projeto pom "  <modules>
    <module>modules/app</module>
  </modules>" ""
  cat > modules/app/pom.xml << POM
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <parent>
    <groupId>br.com.exemplo</groupId>
    <artifactId>teste</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <relativePath>../../pom.xml</relativePath>
  </parent>
  <artifactId>app</artifactId>
  <dependencies>$DEPENDENCIAS
  </dependencies>
  <build><plugins>$PLUGIN_QUARKUS</plugins></build>
</project>
POM
  cp pom.xml pom.antes
  cp modules/app/pom.xml app.antes
  recusa "nome com caminho" gerar ../fora
  recusa "runner inexistente" gerar dominio-compras --runner-folder modules/nada
  cmp -s pom.xml pom.antes || falhou "um erro de uso alterou o pom.xml"

  gerar dominio-avulso > gerar.log 2>&1 || { tail -40 gerar.log; falhou "gerar sem arch-check"; }
  grep -q "Sem 'arch-check'" gerar.log || falhou "não avisou a falta do arch-check"
  passou "gera e compila sem arch-check, com aviso"
  remover dominio-avulso --sim > /dev/null
  [ ! -e modules/dominio-avulso ] && cmp -s modules/app/pom.xml app.antes || falhou "remover não desfez o registro"
  if grep -q "dominio-avulso" pom.xml; then falhou "sobrou referência no pom.xml"; fi
  passou "remover desfaz o registro"

  gerar --arch --sem-compilar > /dev/null
  gerar dominio-compras > gerar.log 2>&1 || { tail -40 gerar.log; falhou "gerar dominio-compras"; }
  gerar dominio-nota-fiscal --kafka --grpc > gerar.log 2>&1 || { tail -40 gerar.log; falhou "gerar com Kafka e gRPC"; }
  passou "gera e compila, com e sem Kafka e gRPC"
  [ ! -e modules/dominio-compras/src/main/proto ] || falhou "gRPC veio sem --grpc"
  recusa "módulo que já existe" gerar dominio-compras
  ./mvnw -q -DskipTests package > pacote.log 2>&1 || { tail -40 pacote.log; falhou "build do Quarkus"; }
  passou "o Quarkus monta a aplicação com os módulos"
  testar_violacoes modules/dominio-compras/src/main/java/com/exemplo/compras modules/dominio-compras/target/surefire-reports

  recusa "remover pasta que não é módulo" remover src --sim
  recusa "remover o runner" remover app --sim
  recusa "remover sem confirmação" remover dominio-compras
  [ -d src ] && [ -d modules/app ] && [ -d modules/dominio-compras ] || falhou "remover apagou o que não devia"
}

testar_unico() {
  mkdir -p src/main/java/com/exemplo/legado/domain
  criar_projeto jar "  <dependencies>$DEPENDENCIAS
  </dependencies>" "$PLUGIN_QUARKUS"
  # Código antigo que viola as regras: fora da lista, não pode quebrar o projeto
  echo 'package com.exemplo.legado.domain; @jakarta.ws.rs.Path("/antigo") public class Antigo { }' \
    > src/main/java/com/exemplo/legado/domain/Antigo.java

  gerar --arch > gerar.log 2>&1 || { tail -40 gerar.log; falhou "gerar regras"; }
  gerar compras > gerar.log 2>&1 || { tail -40 gerar.log; falhou "gerar compras"; }
  gerar nota-fiscal --kafka --grpc > gerar.log 2>&1 || { tail -40 gerar.log; falhou "gerar com Kafka e gRPC"; }
  passou "gera e compila, com e sem Kafka e gRPC"
  [ ! -e modules ] || falhou "criou modules/ em projeto de um módulo só"
  recusa "módulo que já existe" gerar compras
  ./mvnw -q -DskipTests package > pacote.log 2>&1 || { tail -40 pacote.log; falhou "build do Quarkus"; }
  passou "o Quarkus monta a aplicação com os pacotes"
  testar_violacoes src/main/java/com/exemplo/compras target/surefire-reports

  echo "com.exemplo.digitadoerrado" >> src/test/resources/arquitetura/modulos-ddd.txt
  ./mvnw -q test > lista.log 2>&1 || true
  grep -q "digitadoerrado" lista.log || falhou "nome errado na lista passou"
  passou "nome errado na lista é detectado"

  recusa "remover pacote fora da lista" remover legado --sim
  remover compras --sim > /dev/null
  [ ! -e src/main/java/com/exemplo/compras ] && [ -e src/main/java/com/exemplo/legado ] || falhou "remover pacote"
  if grep -q "com.exemplo.compras" src/test/resources/arquitetura/modulos-ddd.txt; then falhou "sobrou na lista"; fi
  passou "remover apaga só o pacote pedido"
}

modos=("$@")
[ $# -gt 0 ] || modos=(modular unico)
for MODO in "${modos[@]}"; do
  case "$MODO" in modular | unico) ;; *) echo "Uso: $0 [modular|unico]"; exit 1 ;; esac
done
bash "$FERRAMENTAS/mvnw" -f "$FERRAMENTAS/pom.xml" -q clean install -DskipTests
export ARCHETYPES_INSTALADOS=1

declare -A processos
for MODO in "${modos[@]}"; do
  mkdir "$PASTA/$MODO"
  (cd "$PASTA/$MODO" && "testar_$MODO") > "$PASTA/$MODO.log" 2>&1 &
  processos[$MODO]=$!
done
resultado=0
for MODO in "${modos[@]}"; do
  wait "${processos[$MODO]}" || { resultado=1; echo "❌ [$MODO] parou antes do fim"; }
  cat "$PASTA/$MODO.log"
done
exit $resultado
