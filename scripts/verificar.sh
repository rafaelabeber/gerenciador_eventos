#!/usr/bin/env bash
# Verificação completa usada pelo harness e pelas skills: build + todos os testes + cobertura + SpotBugs +
# segredos. Gera um resumo em target/verificacao.md. Código de saída ≠ 0 se algum critério falhar.
#   Uso: scripts/verificar.sh            (usa xvfb-run se disponível, para incluir o E2E)
#        COBERTURA_MINIMA=85 scripts/verificar.sh
set -uo pipefail
cd "$(dirname "$0")/.."
MIN="${COBERTURA_MINIMA:-80}"
RES=target/verificacao.md
MVN=(mvn -B clean verify -Psecurity)
if command -v xvfb-run >/dev/null && [ -z "${DISPLAY:-}" ]; then
  MVN=(xvfb-run -a -s "-screen 0 1366x850x24" "${MVN[@]}")
fi
echo ">> ${MVN[*]}"
"${MVN[@]}" > /tmp/verificar-mvn.log 2>&1; STATUS_MVN=$?
mkdir -p target
{
  echo "# Verificação — $(date '+%d/%m/%Y %H:%M')"
  echo
  echo "## Testes"
  for d in surefire-reports failsafe-reports; do
    if ls target/$d/TEST-*.xml >/dev/null 2>&1; then
      awk -v d="$d" 'match($0, /<testsuite [^>]*>/) {
          s = substr($0, RSTART, RLENGTH)
          for (k in a) delete a[k]
          n = split("tests failures errors skipped", campos, " ")
          for (i = 1; i <= n; i++) if (match(s, campos[i] "=\"[0-9]+\"")) { v = substr(s, RSTART, RLENGTH); gsub(/[^0-9]/, "", v); t[campos[i]] += v }
        }
        END { printf "- %s: %d testes, %d falhas, %d erros, %d ignorados\n", d, t["tests"], t["failures"], t["errors"], t["skipped"] }' target/$d/TEST-*.xml
    fi
  done
  echo
  [ -f target/site/jacoco/jacoco.csv ] && scripts/resumo-cobertura.sh
} > "$RES"
FALHA=0
[ $STATUS_MVN -ne 0 ] && { echo "FALHOU: build/testes/SpotBugs (veja /tmp/verificar-mvn.log)"; FALHA=1; }
if [ -f target/site/jacoco/jacoco.csv ]; then
  COB=$(awk -F, 'NR>1 { m+=$8; c+=$9 } END { printf "%.1f", 100*c/(c+m) }' target/site/jacoco/jacoco.csv)
  if awk -v c="$COB" -v m="$MIN" 'BEGIN { exit !(c < m) }'; then echo "FALHOU: cobertura de linhas $COB% < $MIN%"; FALHA=1; else echo "OK: cobertura de linhas $COB% (mínimo $MIN%)"; fi
fi
scripts/verificar-segredos.sh || FALHA=1
grep -E "testes," "$RES"
echo "Resumo: $RES"
exit $FALHA
