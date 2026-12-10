---
name: auditoria-seguranca
description: Audita a segurança do Gerenciador de Eventos (somente esta aplicação) — senhas, login, permissões, acesso sem autorização e após revogação, SQL e validação de entrada, arquivos/mídias, segredos e dependências vulneráveis — e atualiza docs/AUDITORIA_SEGURANCA.md classificando achados como confirmado, suspeito ou sem problema.
---

# Skill: auditoria de segurança

## Escopo e regra
Somente esta aplicação e seu repositório. Não testar sistemas de terceiros nem serviços externos.

## Pré-condições
- Build compilando (`mvn -B compile`).
- Para CVEs de dependências: acesso à NVD (`services.nvd.nist.gov`) e, de preferência, uma chave gratuita
  passada como `-DnvdApiKey=...` **pela linha de comando ou variável de ambiente — nunca versionada**.

## Comandos e o que cada um verifica
| # | Área | Comando | Evidência |
|---|---|---|---|
| 1 | Testes de segurança SEG-01..SEG-08 (senhas, SQLi, sessão, acesso direto, enumeração, força bruta, travessia de caminho, autoelevação) | `mvn -B verify -Dit.test=SegurancaIT` | `target/failsafe-reports/*SegurancaIT.txt` |
| 2 | Matriz de permissões e revogação | `mvn -B verify -Dit.test=RequisitosCaixaPretaIT` | idem |
| 3 | Análise estática (SpotBugs + FindSecBugs) | `mvn -B -Psecurity -DskipTests compile spotbugs:check` | `target/spotbugsXml.xml` |
| 4 | Dependências vulneráveis (OWASP) | `mvn -B -Pdependency-check verify -DskipTests` | `target/dependency-check-report.html` |
| 5 | Dependências desatualizadas | `mvn -B org.codehaus.mojo:versions-maven-plugin:2.19.1:display-dependency-updates` | saída do console |
| 6 | Segredos no repositório | `scripts/verificar-segredos.sh` | saída do script |
| 7 | Revisão manual dirigida | `grep -rn "createStatement\|executeQuery(\"" src/main/java` ; `grep -rn "import java.sql" src/main/java/br/edu/prj/eventos/view` (deve ser vazio) | anotações no relatório |

## Critérios de sucesso
- 1, 2 e 6 sem falhas; 3 com `BugInstance size is 0` (achados restantes revisados e excluídos **com justificativa**).
- 4 sem CVSS ≥ 7 (o perfil falha o build nesse caso). Se não houver rede, registrar "não executado" e o motivo — nunca "sem vulnerabilidades".

## Coleta de resultados
Atualize `docs/AUDITORIA_SEGURANCA.md` com, para cada item: **classificação** (Confirmado / Suspeito / Sem problema / Não verificado), **como foi obtida** (teste automatizado, ferramenta, revisão manual) e **evidência** (arquivo/teste). Copie relatórios brutos para `docs/relatorios/`.

## Diagnóstico
- SpotBugs `SQL_INJECTION_JDBC`: confirme se a string SQL contém apenas constantes. Se houver entrada do usuário concatenada → **confirmado**, corrigir com `?`.
- `PATH_TRAVERSAL_*`: confirme se o nome vem do usuário e se passa por `ProcessadorMidia.sanitizarNome`.
- `NP_*`/`OS_OPEN_STREAM`: bugs reais de robustez — corrigir.
- Dependency-check falhando por rede (`UnknownHost`, 403) → ambiente sem acesso; não é vulnerabilidade.

## Orientação de correção
- Corrija na camada de serviço/repositório; acrescente um teste SEG-xx que reproduza o problema.
- Exclusões no SpotBugs só com comentário em `config/spotbugs-exclude.xml` e linha correspondente no relatório.
