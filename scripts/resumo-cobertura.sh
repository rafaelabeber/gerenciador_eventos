#!/usr/bin/env bash
# Gera um resumo em Markdown a partir do CSV do JaCoCo (cobertura de linhas e ramificações por pacote
# e as classes menos cobertas). Uso: scripts/resumo-cobertura.sh [target/site/jacoco/jacoco.csv] > saida.md
set -euo pipefail
CSV="${1:-target/site/jacoco/jacoco.csv}"
[ -f "$CSV" ] || { echo "CSV não encontrado: $CSV (execute 'mvn verify' antes)" >&2; exit 1; }

pct() { awk -v c="$1" -v m="$2" 'BEGIN { t = c + m; if (t == 0) print "—"; else printf "%.1f%%", 100 * c / t }'; }

# Colunas: GROUP,PACKAGE,CLASS,INSTRUCTION_MISSED,INSTRUCTION_COVERED,BRANCH_MISSED,BRANCH_COVERED,LINE_MISSED,LINE_COVERED,...
read -r LM LC BM BC < <(awk -F, 'NR>1 { lm+=$8; lc+=$9; bm+=$6; bc+=$7 } END { print lm, lc, bm, bc }' "$CSV")
echo "## Cobertura total"
echo
echo "| Métrica | Cobertas | Total | % |"
echo "|---|---:|---:|---:|"
echo "| Linhas | $LC | $((LC + LM)) | $(pct "$LC" "$LM") |"
echo "| Ramificações (branches) | $BC | $((BC + BM)) | $(pct "$BC" "$BM") |"
echo
echo "## Por pacote"
echo
echo "| Pacote | Linhas | Ramificações |"
echo "|---|---:|---:|"
awk -F, 'NR>1 { lm[$2]+=$8; lc[$2]+=$9; bm[$2]+=$6; bc[$2]+=$7 }
  END { for (p in lm) printf "%s %d %d %d %d\n", p, lc[p], lm[p], bc[p], bm[p] }' "$CSV" | sort |
while read -r P C M BCv BMv; do
  echo "| \`${P#br.edu.prj.eventos}\` | $(pct "$C" "$M") ($C/$((C + M))) | $(pct "$BCv" "$BMv") |"
done
echo
echo "## Classes com mais linhas não testadas (top 12)"
echo
echo "| Classe | Linhas não cobertas | Cobertura de linhas |"
echo "|---|---:|---:|"
awk -F, 'NR>1 && $8 > 0 { printf "%d %s.%s %d\n", $8, $2, $3, $9 }' "$CSV" | sort -rn | head -12 |
while read -r M NOME C; do
  echo "| \`${NOME#br.edu.prj.eventos.}\` | $M | $(pct "$C" "$M") |"
done
