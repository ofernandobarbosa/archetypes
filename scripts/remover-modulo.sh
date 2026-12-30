#!/bin/bash
# Remove um módulo gerado por gerar-modulo.sh. Rode na raiz do projeto.
set -euo pipefail

SCRIPT_PATH="${BASH_SOURCE[0]}"
while [ -h "$SCRIPT_PATH" ]; do
  SCRIPT_DIR="$(cd -P "$(dirname "$SCRIPT_PATH")" && pwd)"
  SCRIPT_PATH="$(readlink "$SCRIPT_PATH")"
  [[ $SCRIPT_PATH != /* ]] && SCRIPT_PATH="$SCRIPT_DIR/$SCRIPT_PATH"
done
SCRIPT_DIR="$(cd -P "$(dirname "$SCRIPT_PATH")" && pwd)"
source "$SCRIPT_DIR/comum.sh"

USO="Uso: ./remover-modulo.sh <nome-do-modulo> [--modo modular|unico] [--pacote <pacote>] [--runner-folder <pasta>] [--sim]"
MODO="" PACOTE_BASE="" RUNNER="modules/app" SIM=false NOME=""
while [ $# -gt 0 ]; do
  case "$1" in
    --sim) SIM=true ;;
    -h | --help) echo "$USO"; exit 0 ;;
    --modo | --pacote | --runner-folder)
      [ $# -ge 2 ] || erro "Faltou o valor de $1."
      case "$1" in --modo) MODO="$2" ;; --pacote) PACOTE_BASE="$2" ;; *) RUNNER="$2" ;; esac
      shift ;;
    -*) erro "Opção desconhecida: $1. $USO" ;;
    *) [ -z "$NOME" ] || erro "Informe um módulo só."; NOME="$1" ;;
  esac
  shift
done
[ -n "$NOME" ] || erro "Informe o nome do módulo. $USO"
validar_nome "$NOME"
[ "$NOME" != "arch-check" ] || erro "Os outros módulos dependem do arch-check. Remova-o à mão, se for o caso."
ler_projeto

# Só apaga o que está registrado como módulo DDD: nunca uma pasta qualquer com o mesmo nome.
if [ "$MODO" = modular ]; then
  exigir_runner
  ALVO="modules/$NOME"
  [ "$ALVO" != "$RUNNER" ] || erro "'$NOME' é o módulo que sobe a aplicação."
  grep -qF "<module>$ALVO</module>" pom.xml || erro "'$ALVO' não está em <modules> do pom.xml. Nada foi removido."
  ALVOS=("$ALVO")
else
  PACOTE="$PACOTE_BASE.$(sufixo_pacote "$NOME")"
  grep -qxF "$PACOTE" "$LISTA_DDD" 2> /dev/null || erro "'$PACOTE' não está em $LISTA_DDD. Nada foi removido."
  ALVOS=("src/main/java/${PACOTE//./\/}" "src/test/java/${PACOTE//./\/}")
fi

echo "🗑️  Serão apagados:"
for alvo in "${ALVOS[@]}"; do
  if [ -d "$alvo" ]; then echo "   $alvo ($(find "$alvo" -type f -not -path '*/target/*' | wc -l | tr -d ' ') arquivos)"; fi
done
if ! $SIM; then
  read -r -p "Digite '$NOME' para confirmar: " resposta || resposta=""
  [ "$resposta" = "$NOME" ] || erro "Cancelado. Nada foi removido."
fi

if [ "$MODO" = modular ]; then
  pom remover pom.xml "$RUNNER/pom.xml" "$NOME"
else
  linhas="$(grep -vxF "$PACOTE" "$LISTA_DDD" || true)"
  printf '%s\n' "$linhas" > "$LISTA_DDD"
fi
for alvo in "${ALVOS[@]}"; do rm -rf -- "${alvo:?}"; done

echo "✅ '$NOME' removido. Compile o projeto para achar usos que sobraram."
if [ "$MODO" = unico ]; then echo "   As dependências do pom.xml e os arquivos .proto foram mantidos."; fi
