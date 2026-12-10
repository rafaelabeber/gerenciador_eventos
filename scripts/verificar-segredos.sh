#!/usr/bin/env bash
# Procura credenciais/segredos reais versionáveis (chaves privadas, tokens de nuvem/GitHub, senhas em URLs JDBC,
# arquivos .env/.pem/.p12). As credenciais FICTÍCIAS de demonstração (Admin@123, Autor@123, Visual@123) são
# esperadas e não contam como achado. Saída: lista de achados; código 1 se houver algum.
set -uo pipefail
cd "$(dirname "$0")/.."
ARQUIVOS=$(git ls-files --cached --others --exclude-standard 2>/dev/null || find . -type f -not -path './target/*' -not -path './.git/*')
PADROES='-----BEGIN [A-Z ]*PRIVATE KEY-----|AKIA[0-9A-Z]{16}|gh[pousr]_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{40,}|xox[baprs]-[A-Za-z0-9-]{10,}|sk-[A-Za-z0-9_-]{32,}|AIza[0-9A-Za-z_-]{35}|jdbc:[a-z]+://[^ ]*password='
ACHADOS=0
while IFS= read -r f; do
  [ -f "$f" ] || continue
  case "$f" in *.png|*.jpg|*.ico|*.icns|*.mp4|*.db|*.gevt|*.jar) continue;; esac
  case "$f" in scripts/verificar-segredos.sh) continue;; esac
  if grep -EnI -e "$PADROES" "$f" >/dev/null 2>&1; then
    grep -EnI -e "$PADROES" "$f" | sed "s|^|$f:|"; ACHADOS=$((ACHADOS + 1))
  fi
  case "$(basename "$f")" in .env|*.pem|*.p12|*.jks|*.keystore|id_rsa*) echo "$f: arquivo sensível versionado"; ACHADOS=$((ACHADOS + 1));; esac
done <<< "$ARQUIVOS"
if [ "$ACHADOS" -eq 0 ]; then echo "OK: nenhum segredo real encontrado ($(echo "$ARQUIVOS" | wc -l) arquivos verificados)."; exit 0; fi
echo "ATENÇÃO: $ACHADOS arquivo(s) com possíveis segredos."; exit 1
