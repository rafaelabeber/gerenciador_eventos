# CLAUDE.md — harness do agente para o Gerenciador de Eventos

Este arquivo é lido automaticamente pelo agente de programação (Claude Code) ao abrir o repositório.
Ele define **como o agente deve trabalhar** neste projeto: comandos, regras de arquitetura, critérios de
aceitação e onde ficam as skills de testes, cobertura e auditoria.

## Projeto em uma frase
Aplicação desktop Java 17 (Swing + FlatLaf) com SQLite para cadastrar eventos, armazenar imagens/vídeos
**dentro do banco** e compartilhá-los com visualizadores, com perfis Administrador, Autor e Visualizador.

## Comandos (sempre a partir da raiz)
| Objetivo | Comando |
|---|---|
| Compilar | `mvn -B compile` |
| Testes unitários | `mvn -B test` |
| Todos os testes + cobertura (precisa de display para o E2E) | `xvfb-run -a -s "-screen 0 1366x850x24" mvn -B verify` |
| Sem display (E2E é ignorado via `assumeFalse(headless)`) | `mvn -B verify` |
| Análise estática de segurança | `mvn -B -Psecurity -DskipTests compile spotbugs:check` |
| CVEs de dependências (precisa acessar a NVD) | `mvn -B -Pdependency-check verify -DskipTests` |
| Procura de segredos | `scripts/verificar-segredos.sh` |
| Resumo de cobertura | `scripts/resumo-cobertura.sh` |
| Verificação completa | `scripts/verificar.sh` |
| JAR executável | `mvn -B package -DskipTests` → `target/app/gerenciador-eventos.jar` |
| Instalador | `mvn -B -Pinstaller package -DskipTests -Djpackage.type=deb` (ou `app-image`, `msi`, `exe`, `dmg`) |

## Regras de arquitetura (não violar)
1. Camadas em `br.edu.prj.eventos`: `domain` → `repository` (interfaces) → `repository.jdbc` → `service` →
   `controller` → `view`. Dependências apenas "para baixo".
2. **Nenhum SQL fora de `repository.jdbc`.** Sempre `PreparedStatement` com `?`; nunca concatenar entrada
   do usuário em SQL (apenas constantes da própria classe).
3. **A `view` só conhece `controller` e `domain`.** Nunca importa `service`, `repository` ou `java.sql`.
4. Toda regra de permissão (perfil, autoria, compartilhamento) fica no `service` (`ControleAcesso`,
   `Sessao.exigirPerfil`). A interface apenas esconde botões — isso **não** é controle de acesso.
5. Controllers devolvem `Resultado<T>`; exceções de negócio viram mensagem amigável em `Acao`.
6. Senhas: somente `PasswordHasher` (PBKDF2-SHA256 + salt). Nunca logar senha, hash ou conteúdo de mídia.
7. Novas validações de entrada vão para `Validador`; novos formatos de mídia para `FormatoMidia`
   (assinatura binária obrigatória).
8. Nenhuma credencial real no repositório. Credenciais de demonstração são fictícias e documentadas.

## Convenções
- Código e mensagens em português; nomes de testes descrevem o comportamento esperado (`@DisplayName`).
- Testes: `*Test` = unitário (Surefire), `*IT` = integração/caixa-preta/segurança (Failsafe),
  `*E2E` = interface gráfica com AssertJ Swing (Failsafe). Banco sempre em diretório temporário (`@TempDir`).
- Componentes Swing que o E2E usa têm `setName("tela.componente")` — preserve esses nomes.

## Definição de pronto (checklist do agente)
- [ ] `mvn -B verify` verde (com `xvfb-run` para incluir o E2E).
- [ ] Cobertura de linhas total ≥ 80% (regra verificada em `scripts/verificar.sh`).
- [ ] `spotbugs:check` sem achados novos; exclusões novas justificadas em `config/spotbugs-exclude.xml`
      **e** em `docs/AUDITORIA_SEGURANCA.md`.
- [ ] `scripts/verificar-segredos.sh` retorna OK.
- [ ] Regra nova de negócio tem teste unitário **e** cenário de caixa-preta quando vier do enunciado.
- [ ] Documentação (`README.md`, `docs/`) atualizada; registro de uso de IA em `docs/USO_DE_IA.md`.

## Skills disponíveis (`.claude/skills/`)
- `executar-testes` — roda os níveis de teste, coleta resultados e diagnostica falhas.
- `cobertura` — gera e interpreta o relatório JaCoCo.
- `auditoria-seguranca` — SpotBugs/FindSecBugs, dependências, segredos e testes SEG-xx.
- `teste-caixa-preta` — deriva e executa cenários a partir dos requisitos do enunciado.
- `gerar-instalador` — gera o pacote com `jpackage` e valida a execução.
