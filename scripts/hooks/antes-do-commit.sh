#!/usr/bin/env bash
# Hook PreToolUse do Claude Code: quando o agente tenta executar "git commit", roda a procura de segredos e
# bloqueia o commit (código 2) se algo for encontrado. Para outros comandos, não faz nada.
entrada=$(cat)
if printf '%s' "$entrada" | grep -q '"command"[^}]*git commit'; then
  raiz="$(cd "$(dirname "$0")/../.." && pwd)"
  if ! saida=$("$raiz/scripts/verificar-segredos.sh" 2>&1); then
    echo "Commit bloqueado pelo harness: possível segredo no repositório." >&2
    echo "$saida" >&2
    exit 2
  fi
fi
exit 0
