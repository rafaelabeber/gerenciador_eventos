---
name: cobertura
description: Gera o relatório JaCoCo (linhas e ramificações) do Gerenciador de Eventos, resume por pacote e interpreta as partes não testadas. Use quando pedirem cobertura, ao fechar uma entrega ou para decidir onde faltam testes.
---

# Skill: cobertura de testes

## Tarefa
Medir a cobertura (linhas e ramificações) somando testes unitários, de integração e E2E, e explicar o que não está coberto e por quê.

## Pré-condições
- Mesmas da skill `executar-testes`. Sem display, as telas ficam com cobertura menor (o E2E é ignorado).

## Comandos
```bash
xvfb-run -a -s "-screen 0 1366x850x24" mvn -B clean verify   # gera os .exec e o relatório
scripts/resumo-cobertura.sh                                   # tabela Markdown (total, por pacote, piores classes)
```
Configuração no `pom.xml`: agentes separados (`jacoco-ut.exec` e `jacoco-it.exec`), `merge` em `jacoco-total.exec` e `report` em `target/site/jacoco/` (`index.html`, `jacoco.csv`, `jacoco.xml`). Só unitários: `target/site/jacoco-ut/`.

## Critérios de sucesso
- Linhas ≥ 80% no total (verificado por `scripts/verificar.sh`, variável `COBERTURA_MINIMA`).
- Camadas de regra (`service`, `service.security`, `repository.jdbc`, `controller`) ≥ 90% de linhas.
- Toda classe < 60% tem justificativa no relatório.

## Coleta de resultados
- Salve o resumo em `docs/relatorios/cobertura.md` e copie `target/site/jacoco/` para `docs/relatorios/jacoco/`.
- Registre data, comando e se o E2E rodou.

## Interpretação (o que olhar)
1. **Ramificações < linhas** indicam caminhos de erro pouco exercitados (`catch`, validações): avalie se o caso merece teste.
2. Classes de **inicialização/infraestrutura gráfica** (`App`, `SplashScreen`) normalmente ficam sem cobertura automatizada: são verificadas manualmente/por captura de tela — documente.
3. Diálogos não percorridos pelo E2E (ex.: exportação, redefinir senha) aparecem com 0%: a lógica por trás deles está coberta nos controllers/serviços; diga isso explicitamente.
4. Não persiga 100%: priorize regras de permissão, validação e persistência.

## Diagnóstico de falhas
- `jacoco.csv` ausente → o `verify` não chegou à fase de relatório (algum teste falhou antes) ou os `.exec` não foram gerados (confira `@{surefireArgLine}`/`@{failsafeArgLine}` no `argLine`).
- Cobertura de IT = 0 → o agente do failsafe não foi aplicado; rode `mvn -X` e procure `-javaagent` na linha de comando do fork.

## Orientação de correção
- Para subir cobertura, adicione testes de **comportamento** (caixa-preta ou unitário de regra), não testes que apenas chamam getters.
