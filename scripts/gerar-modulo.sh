#!/bin/bash
# Gera um módulo DDD de 4 camadas ou as regras de arquitetura. Rode na raiz do projeto.
set -euo pipefail

SCRIPT_PATH="${BASH_SOURCE[0]}"
while [ -h "$SCRIPT_PATH" ]; do
  SCRIPT_DIR="$(cd -P "$(dirname "$SCRIPT_PATH")" && pwd)"
  SCRIPT_PATH="$(readlink "$SCRIPT_PATH")"
  [[ $SCRIPT_PATH != /* ]] && SCRIPT_PATH="$SCRIPT_DIR/$SCRIPT_PATH"
done
SCRIPT_DIR="$(cd -P "$(dirname "$SCRIPT_PATH")" && pwd)"
source "$SCRIPT_DIR/comum.sh"

uso() {
  cat << 'USO'
Uso: ./gerar-modulo.sh <nome-do-modulo> [opções]
     ./gerar-modulo.sh --arch [opções]

  --arch                   gera as regras de arquitetura (ArchUnit)
  --modo modular|unico     modular: um módulo Maven por domínio, em modules/
                           unico: um pacote por domínio, em src/main/java
                           Sem a opção, vale "modular" se o pom.xml tem <modules>
  --pacote <pacote>        pacote base do código (padrão: groupId do pom.xml)
  --runner-folder <pasta>  módulo que sobe a aplicação (padrão: modules/app)
  --kafka                  inclui exemplo de consumer e producer Kafka
  --grpc                   inclui exemplo de serviço gRPC
  --sem-compilar           não compila o projeto no fim
USO
}

ARCH=false MODO="" PACOTE_BASE="" RUNNER="modules/app" KAFKA=false GRPC=false COMPILAR=true NOME=""
while [ $# -gt 0 ]; do
  case "$1" in
    --arch) ARCH=true ;;
    --kafka) KAFKA=true ;;
    --grpc) GRPC=true ;;
    --sem-compilar) COMPILAR=false ;;
    -h | --help) uso; exit 0 ;;
    --modo | --pacote | --runner-folder)
      [ $# -ge 2 ] || erro "Faltou o valor de $1."
      case "$1" in --modo) MODO="$2" ;; --pacote) PACOTE_BASE="$2" ;; *) RUNNER="$2" ;; esac
      shift ;;
    -*) uso >&2; erro "Opção desconhecida: $1" ;;
    *) [ -z "$NOME" ] || erro "Informe um módulo só: '$NOME' ou '$1'."; NOME="$1" ;;
  esac
  shift
done

if $ARCH; then
  [ -z "$NOME" ] || erro "Use --arch sem nome de módulo."
  NOME="arch-check"
elif [ -z "$NOME" ]; then
  uso >&2
  erro "Informe o nome do módulo."
elif [ "$NOME" = "arch-check" ]; then
  erro "Para as regras de arquitetura, use --arch."
fi
validar_nome "$NOME"
ler_projeto
[ -f mvnw ] || erro "Não há mvnw na raiz do projeto."
RAIZ="$PWD"

if $ARCH; then
  ARCHETYPE="arquitetura-archetype" PACOTE="$PACOTE_BASE.arquitetura" CLASSE="Regras"
else
  ARCHETYPE="dominio-archetype" PACOTE="$PACOTE_BASE.$(sufixo_pacote "$NOME")" CLASSE=""
  IFS='-' read -r -a partes <<< "${NOME#dominio-}"
  for parte in "${partes[@]}"; do CLASSE+="${parte^}"; done
fi
CAMINHO="${PACOTE//./\/}"

# Tudo é conferido antes de escrever no projeto.
if [ "$MODO" = modular ]; then
  exigir_runner
  DESTINO="modules/$NOME"
elif $ARCH; then
  DESTINO="src/test/java/$CAMINHO"
else
  DESTINO="src/main/java/$CAMINHO"
fi
[ ! -e "$DESTINO" ] || erro "'$DESTINO' já existe. Nada foi alterado."

echo "🚀 Gerando '$NOME' (modo $MODO, pacote $PACOTE)..."
TEMP="$(mktemp -d)"
trap 'rm -rf -- "${TEMP:?}"' EXIT

mvn_silencioso() {
  "$@" > "$TEMP/maven.log" 2>&1 || { grep -E "ERROR|Exception" "$TEMP/maven.log" | head -20 >&2; erro "$FALHA"; }
}

# testar.sh instala uma vez só, porque gera módulos em paralelo.
if [ -z "${ARCHETYPES_INSTALADOS:-}" ]; then
  FALHA="Não foi possível instalar os archetypes locais."
  mvn_silencioso bash "$SCRIPT_DIR/../mvnw" -f "$SCRIPT_DIR/../pom.xml" -q clean install -DskipTests
fi

# Gera em pasta temporária: se algo falhar, o projeto fica como estava.
mkdir "$TEMP/saida"
FALHA="Não foi possível gerar o módulo."
cd "$TEMP/saida"
mvn_silencioso bash "$RAIZ/mvnw" -B org.apache.maven.plugins:maven-archetype-plugin:3.4.1:generate \
  -DarchetypeGroupId=dev.ofernando -DarchetypeArtifactId="$ARCHETYPE" -DarchetypeVersion=1.0-SNAPSHOT \
  -DarchetypeCatalog=local -DinteractiveMode=false \
  -DgroupId="$GRUPO" -DartifactId="$NOME" -Dversion=1.0-SNAPSHOT -Dpackage="$PACOTE" \
  -DparentArtifactId="$ARTEFATO" -DparentVersion=@versao-do-pai@ -DpacoteBase="$PACOTE_BASE" -DdomainClassName="$CLASSE" \
  -Dkafka="$KAFKA" -Dgrpc="$GRPC"
cd "$RAIZ"
GERADO="$TEMP/saida/$NOME"
[ -f "$GERADO/pom.xml" ] || erro "O archetype não gerou o módulo."
INFRA="${GERADO:?}/src/main/java/${CAMINHO:?}/infrastructure"
$KAFKA || rm -rf -- "${INFRA:?}/messaging"
$GRPC || rm -rf -- "${INFRA:?}/grpc" "${GERADO:?}/src/main/proto"
python3 - "$GERADO/pom.xml" "$VERSAO" << 'PY'
import sys
caminho, versao = sys.argv[1:]
texto = open(caminho, encoding="utf-8").read()
open(caminho, "w", encoding="utf-8").write(texto.replace("@versao-do-pai@", versao))
PY

if [ "$MODO" = modular ]; then
  mkdir -p modules
  cp -R "$GERADO" "$DESTINO"
  if $ARCH; then
    pom arch pom.xml
    for modulo in modules/*/; do
      if [ -d "$modulo/src/main/java" ] && [ "$modulo" != "modules/arch-check/" ] &&
        ! grep -q "<artifactId>arch-check</artifactId>" "$modulo/pom.xml"; then
        echo "   ⚠️  '${modulo%/}' ainda não usa as regras. Adicione arch-check com escopo test no pom.xml dele."
      fi
    done
  else
    pom modular pom.xml "$RUNNER/pom.xml" "$NOME"
    if [ -d modules/arch-check ]; then
      pom vincular "$DESTINO/pom.xml"
    else
      echo "   ⚠️  Sem 'arch-check', as camadas não são conferidas. Rode './gerar-modulo.sh --arch' e depois"
      echo "      adicione arch-check com escopo test em $DESTINO/pom.xml."
    fi
  fi
elif $ARCH; then
  mkdir -p "$DESTINO" "$(dirname "$LISTA_DDD")"
  cp -R "$GERADO/src/main/java/$CAMINHO/." "$DESTINO/"
  if [ -f src/test/resources/archunit.properties ]; then
    echo "   ⚠️  archunit.properties já existe e foi mantido. Compare com o do archetype."
  else
    cp "$GERADO/src/main/resources/archunit.properties" src/test/resources/
  fi
  if [ ! -f "$LISTA_DDD" ]; then
    echo "# Pacotes conferidos pelas regras DDD, um por linha. O código que não está aqui fica de fora." > "$LISTA_DDD"
  fi
  pom unico pom.xml --arch
else
  mkdir -p "$DESTINO"
  cp -R "$GERADO/src/main/java/$CAMINHO/." "$DESTINO/"
  opcoes=(--dominio)
  if $KAFKA; then opcoes+=(--kafka); fi
  if $GRPC; then
    opcoes+=(--grpc)
    mkdir -p src/main/proto
    cp -n "$GERADO"/src/main/proto/*.proto src/main/proto/
  fi
  pom unico pom.xml "${opcoes[@]}"
  if [ -f "$LISTA_DDD" ]; then
    grep -qxF "$PACOTE" "$LISTA_DDD" || echo "$PACOTE" >> "$LISTA_DDD"
  else
    echo "   ⚠️  Sem as regras de arquitetura, as camadas não são conferidas. Rode './gerar-modulo.sh --arch' e"
    echo "      inclua $PACOTE em $LISTA_DDD."
  fi
fi

if $COMPILAR; then
  echo "⚙️  Compilando..."
  alvo=()
  if [ "$MODO" = modular ]; then
    alvo=(-pl "$DESTINO" -am)
    if ! $ARCH; then alvo=(-pl "$DESTINO,$RUNNER" -am); fi
  fi
  ./mvnw -q "${alvo[@]}" test-compile || erro "'$NOME' foi gerado em $DESTINO, mas o projeto não compila. Veja os erros acima."
fi

echo "✅ '$NOME' gerado em $DESTINO."
if ! $ARCH; then
  echo "   1. Troque 'agregadoexemplo' pelo nome do agregado e implemente as regras em domain/."
  echo "   2. Crie a migration da tabela de $CLASSE."
fi
