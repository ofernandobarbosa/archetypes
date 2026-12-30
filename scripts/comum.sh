# shellcheck shell=bash disable=SC2034
# Funções usadas por gerar-modulo.sh e remover-modulo.sh. Rode os scripts na raiz do projeto.

LISTA_DDD="src/test/resources/arquitetura/modulos-ddd.txt"

erro() {
  echo "❌ Erro: $1" >&2
  exit 1
}

pom() {
  python3 "$SCRIPT_DIR/pom.py" "$@"
}

# Nome vira pasta, pacote e classe: nada além de letras minúsculas, números e hífen simples.
validar_nome() {
  [[ "$1" =~ ^[a-z][a-z0-9]*(-[a-z0-9]+)*$ ]] ||
    erro "Nome de módulo inválido: '$1'. Use letras minúsculas, números e hífen, como dominio-pagamento."
}

validar_pacote() {
  [[ "$1" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)*$ ]] || erro "Pacote inválido: '$1'. Exemplo: me.toqi"
}

# Preenche GRUPO, ARTEFATO, VERSAO e MODO (se não veio por --modo), a partir do pom.xml da raiz.
ler_projeto() {
  [ -f pom.xml ] || erro "Não há pom.xml aqui. Rode o script na raiz do projeto."
  command -v python3 > /dev/null || erro "O python3 é necessário para alterar o pom.xml."
  local dados
  dados="$(pom info pom.xml)" || exit 1
  { read -r GRUPO; read -r ARTEFATO; read -r VERSAO; read -r MODO_DO_POM; } <<< "$dados"
  MODO="${MODO:-$MODO_DO_POM}"
  case "$MODO" in modular | unico) ;; *) erro "Modo inválido: '$MODO'. Use modular ou unico." ;; esac
  PACOTE_BASE="${PACOTE_BASE:-$GRUPO}"
  validar_pacote "$PACOTE_BASE"
}

exigir_runner() {
  RUNNER="${RUNNER%/}"
  [ -f "$RUNNER/pom.xml" ] ||
    erro "Runner '$RUNNER' não encontrado. Informe a pasta com --runner-folder ou use --modo unico se o projeto tem um módulo só."
}

# dominio-pedido-item -> pedidoitem
sufixo_pacote() {
  local sufixo="${1#dominio-}"
  printf '%s' "${sufixo//-/}"
}
