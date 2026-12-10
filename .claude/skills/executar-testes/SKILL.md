---
name: executar-testes
description: Executa os testes do Gerenciador de Eventos (unitários, integração, caixa-preta, segurança e E2E Swing), coleta os resultados e diagnostica falhas. Use ao alterar código, antes de commit ou quando pedirem para "rodar os testes".
---

# Skill: executar testes

## Tarefa
Rodar a pirâmide de testes, coletar resultados objetivos e, se algo falhar, diagnosticar e propor/aplicar correção.

## Pré-condições
- JDK 17+ (`java -version`) e Maven 3.8+ (`mvn -v`).
- Para o E2E: um display. Em servidor/CI use `xvfb-run` (pacote `xvfb`). Sem display o E2E é **ignorado**
  (não falha) por `assumeFalse(GraphicsEnvironment.isHeadless())` — relate isso explicitamente.
- Nenhum banco real é usado: cada teste cria SQLite em `@TempDir`.

## Comandos
| Nível | Comando | Relatórios |
|---|---|---|
| Unitários (`*Test`, Mockito) | `mvn -B test` | `target/surefire-reports/` |
| Integração + caixa-preta + segurança (`*IT`) | `mvn -B verify -Dit.test='*IT'` | `target/failsafe-reports/` |
| E2E Swing (`*E2E`) | `xvfb-run -a -s "-screen 0 1366x850x24" mvn -B verify -Dit.test=FluxoCompartilhamentoE2E -Dtest=NENHUM -Dsurefire.failIfNoSpecifiedTests=false` | `target/failsafe-reports/`, capturas em `target/e2e-screenshots/` |
| Tudo | `xvfb-run -a -s "-screen 0 1366x850x24" mvn -B verify` | todos acima + JaCoCo |
| Um teste | `mvn -B test -Dtest=EventoServiceTest#nomeDoMetodo` | — |

## Critérios de sucesso
- `BUILD SUCCESS` e, em cada relatório, `failures=0` e `errors=0`.
- E2E executado (não "skipped") quando houver display.
- Nenhum teste desativado com `@Disabled` para "passar" o build.

## Coleta de resultados
```bash
grep -h "<testsuite" target/surefire-reports/TEST-*.xml target/failsafe-reports/TEST-*.xml \
  | sed -E 's/.*name="([^"]+)".*tests="([0-9]+)".*failures="([0-9]+)".*/\1 tests=\2 failures=\3/'
```
Ou `scripts/verificar.sh`, que gera `target/verificacao.md` com totais por nível.
Copie o resumo para `docs/relatorios/` quando for evidência de entrega.

## Diagnóstico de falhas
1. Abra `target/*-reports/<Classe>.txt` (stack trace) e `<Classe>-output.txt` (logs).
2. Classifique:
   - **Asserção de regra de negócio** → compare com o enunciado e `docs/TESTES.md`; o teste pode estar certo e o código errado.
   - **`DataAccessException`/`SQLITE_CONSTRAINT`** → schema (`src/main/resources/db/schema.sql`) ou repositório.
   - **`AcessoNegadoException` inesperada** → `ControleAcesso`/`Sessao`; confira o perfil usado no teste (`AmbienteTeste.entrar`).
   - **E2E: `ComponentLookupException`** → nome do componente (`setName`) mudou ou a janela não abriu; veja capturas em `target/e2e-screenshots/`.
   - **E2E: clique sem efeito sob Xvfb** → sem gerenciador de janelas a posição da janela fica desatualizada; o helper `clicar()` já reaplica `setLocation`; use-o em vez de `window.button(...).click()`.
   - **`InaccessibleObjectException`** em AssertJ Swing → confira `--add-opens java.base/java.util=ALL-UNNAMED` no `failsafe` do `pom.xml`.
3. Reproduza isoladamente com `-Dtest=` / `-Dit.test=`.

## Orientação de correção
- Corrija a causa na camada certa (ver `CLAUDE.md`); não relaxe asserções sem justificar.
- Para bug encontrado, escreva primeiro o teste que falha, depois a correção.
- Rode de novo o nível afetado e, ao final, a suíte completa.
