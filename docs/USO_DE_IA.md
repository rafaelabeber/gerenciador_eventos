# Registro de uso de agente de IA

## 1. Ferramentas

| Ferramenta | Uso |
|---|---|
| **Claude Code** (Anthropic), agente de programação executado em ambiente de nuvem com terminal Linux | Planejamento, implementação, testes, auditoria, documentação, geração de imagens/ícones por script, instalador |
| Ferramentas acionadas pelo agente | Maven, JDK 21 (`jpackage`), Xvfb (tela virtual para E2E e capturas), ImageMagick (`import`), ffmpeg (vídeo de demonstração), Python + Pillow (ícones e imagens de exemplo), SpotBugs/FindSecBugs |

O harness que orienta o agente neste repositório está em [`CLAUDE.md`](../CLAUDE.md), [`.claude/settings.json`](../.claude/settings.json)
(permissões e hook que bloqueia commit com segredo) e [`.claude/skills/`](../.claude/skills).

## 2. Prompt inicial

> (anexo: enunciado "Trabalho de PRJ — Gerenciador de Eventos", 15 páginas)
> "execute esse projeto utilizando todas as boas praticas em programação em java"

O agente leu o enunciado inteiro e o transformou em uma lista de tarefas rastreável:

1. Estrutura Maven + camadas de domínio/persistência
2. Serviços, controllers e exportação/importação
3. Interface Swing (splash, telas, ícones)
4. Testes (unitários, integração, caixa-preta, E2E), JaCoCo, auditoria
5. Harness, skills, documentação, instalador, commit/push

## 3. O que foi delegado ao agente

| Etapa | Tarefa delegada | Verificação feita |
|---|---|---|
| Arquitetura | Definir camadas, pacotes e regras de dependência; modelo de dados com FKs e `UNIQUE` | Revisão do enunciado (seção 7); `grep` garantindo que `view` não importa `service`/`java.sql` |
| Domínio e persistência | Records, repositórios JDBC parametrizados, transações | `RepositoriosIT` (SQLite real) |
| Regras de negócio | Serviços com permissões no backend, validações, hash de senha, limite de tentativas | Testes unitários com Mockito + caixa-preta |
| Mídias | BLOB no SQLite, assinatura binária, miniaturas, reprodução via arquivo temporário controlado | `ProcessadorMidiaTest`, `FormatoMidiaTest`, SEG-07 |
| Exportação/importação | JSON e formato binário próprio, importação atômica com remapeamento de ids | `CodecsTest`, `ExportacaoImportacaoIT`; exemplos gerados e reimportados (`exemplos/exportacao/`) |
| Interface | Tema, 27 ícones SVG próprios, splash, ícone do app, 11 telas | Capturas de tela automáticas revisadas visualmente pelo agente |
| Testes | 197 testes em 5 níveis, E2E com AssertJ Swing | Execução real de `mvn verify` |
| Auditoria | SpotBugs/FindSecBugs, procura de segredos, testes SEG-01..08 | Relatório com classificação e evidências |
| Instalador | Perfil `jpackage` multiplataforma | `.deb` gerado, extraído e executado em diretório isolado |

## 4. Decisões e correções relevantes durante o desenvolvimento

O agente executou cada etapa e corrigiu o que as ferramentas apontaram. Registro dos casos mais importantes:

1. **Convergência de dependências** — o `maven-enforcer` acusou duas versões de `slf4j-api` (2.0.20 × 2.0.17).
   Decisão: fixar a versão em `dependencyManagement` em vez de desligar a regra.
2. **Camadas** — na primeira versão, telas dependiam de `RelatorioImportacao` dentro de `service.io`. Para
   cumprir "a view só conhece controller e domain", a classe foi movida para `domain`.
3. **E2E sob tela virtual** — sem gerenciador de janelas no Xvfb, o Java acreditava que novas janelas estavam
   em (0,0) enquanto o servidor X as desenhava centralizadas; os cliques do robô caíam fora dos botões.
   O agente diagnosticou com log de eventos AWT e capturas, e resolveu reaplicando a posição da janela
   antes de cada clique (helper `clicar`) e trocando asserções imediatas por esperas com tempo limite.
   Também foi necessário `--add-opens java.base/java.util=ALL-UNNAMED` para o AssertJ Swing no Java 21.
4. **Contraste** — ao revisar as capturas, ícones verde-azulados sobre botões azuis ficaram pouco legíveis;
   botões primários passaram a usar a versão branca dos ícones.
5. **Análise estática** — a primeira execução do SpotBugs/FindSecBugs trouxe 21 alertas. O agente corrigiu os
   5 defeitos reais (recurso não fechado, 4 possíveis `NullPointerException` com caminhos sem nome de arquivo) e
   revisou um a um os 16 restantes, documentando por que são falsos positivos (ex.: SQL montado só com
   constantes) em `config/spotbugs-exclude.xml` e em `AUDITORIA_SEGURANCA.md`.
6. **Script de segredos** — o primeiro teste com uma chave falsa plantada **não** a detectou: o padrão começava
   com `-----` e o `grep` o interpretava como opção. Corrigido com `grep -e`; o teste passou a detectar.
7. **Limites do ambiente** — a NVD estava bloqueada na rede do agente, então o OWASP Dependency-Check não pôde
   rodar. Decisão: **não** declarar "sem vulnerabilidades"; o relatório registra "Não verificado" e como executar.
8. **Instalador** — o `.deb` exigiu `fakeroot`; opções de atalho/menu variam por tipo de pacote, então foram
   criados perfis ativados por `-Djpackage.type` para não quebrar o `app-image`.

9. **Instalador do Windows** — o `jpackage` não gera pacotes para outro sistema operacional. Decisão: um
   workflow do GitHub Actions em máquina Windows (`windows-2022`, WiX 3) gera o `.msi` e o `.zip` portátil;
   a primeira execução terminou com sucesso.

## 5. Limites e responsabilidade humana

- O código foi gerado pelo agente e verificado por execução real de testes e ferramentas; ainda assim deve ser
  lido e compreendido pela equipe antes da entrega/apresentação.
- Integrantes informados pela equipe e registrados em `src/main/resources/app.properties` (`app.integrantes`).
- Recomenda-se executar o perfil `dependency-check` numa máquina com acesso à internet antes da entrega.
- O histórico completo da sessão (prompts e respostas) fica disponível na própria ferramenta; os commits deste
  repositório trazem o trailer `Co-Authored-By` identificando a participação do agente.
