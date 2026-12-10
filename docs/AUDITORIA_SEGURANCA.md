# Auditoria de segurança

**Escopo:** somente esta aplicação (código, banco local, arquivos do repositório e dependências).
Nenhum sistema de terceiros foi testado. **Data:** 10/12/2026. **Procedimento:** skill
[`.claude/skills/auditoria-seguranca`](../.claude/skills/auditoria-seguranca/SKILL.md).

Legenda: **Confirmado** = problema real encontrado (e o que foi feito) · **Suspeito** = ferramenta apontou ou
há risco residual não comprovado · **Sem problema** = verificado e não encontrado · **Não verificado** = não foi
possível executar a verificação.

## 1. Resumo

| # | Área | Classificação | Como foi obtida |
|---|---|---|---|
| A1 | Armazenamento de senhas | Sem problema | Teste SEG-01 + revisão de `PasswordHasher` |
| A2 | Credenciais/segredos no repositório | Sem problema | `scripts/verificar-segredos.sh` + revisão |
| A3 | Login (força bruta, enumeração, conta inativa) | Sem problema | Testes SEG-06, CP-01..06 + revisão de `AuthService` |
| A4 | Permissões por perfil (chamada direta, sem interface) | Sem problema | Testes CP-11..16, SEG-03, SEG-08 |
| A5 | Acesso sem autorização e após revogação | Sem problema | Testes SEG-04, SEG-05, CP-28 |
| A6 | Injeção de SQL | Sem problema (alertas do FindSecBugs = falso positivo) | Teste SEG-02 + SpotBugs + revisão de todas as consultas |
| A7 | Validação de entrada | Sem problema | `ValidadorTest` (23), CP-17..21 |
| A8 | Arquivos, caminhos e mídias | Sem problema / 1 risco residual (Suspeito) | SEG-07, `ProcessadorMidiaTest`, `FormatoMidiaTest`, CP-24 |
| A9 | Robustez (análise estática) | **Confirmado — 5 defeitos corrigidos** | SpotBugs + FindSecBugs |
| A10 | Importação de arquivos maliciosos/corrompidos | Sem problema | `CodecsTest`, `ExportacaoImportacaoIT` |
| A11 | Dependências vulneráveis | **Não verificado (CVE)** / Sem problema (versões) | Perfil OWASP sem acesso à NVD neste ambiente; `versions:display-dependency-updates` |
| A12 | Dados sensíveis em logs e mensagens | Sem problema | Revisão de `logback.xml`, `Usuario.toString`, mensagens de erro |

## 2. Detalhamento

### A1 — Senhas (Sem problema)
- PBKDF2-HMAC-SHA256, **310 000 iterações**, salt aleatório de 16 bytes (`SecureRandom`) por senha, formato
  `pbkdf2-sha256$iter$salt$hash`; comparação em tempo constante (`MessageDigest.isEqual`).
- Senhas trafegam como `char[]` e são zeradas após o uso; `Usuario.toString()` não mostra o hash.
- **SEG-01** lê o banco diretamente e confere que todo `senha_hash` está no formato PBKDF2, não contém a senha
  em texto e que os salts são todos distintos (inclusive de usuários com a mesma senha, como `autor` e `autor2`). `PasswordHasherTest` cobre formato, salt único, senha errada e hash adulterado.

### A2 — Segredos no repositório (Sem problema)
- `scripts/verificar-segredos.sh` procura chaves privadas, tokens (AWS, GitHub, Slack, Google, OpenAI-like),
  senhas em URLs JDBC e arquivos `.env/.pem/.p12/.jks`. Resultado: **OK, 0 achados**. O script foi validado
  com uma chave falsa plantada temporariamente (detectada, saída 1).
- As únicas senhas no repositório são as **credenciais fictícias de demonstração** (README), exigidas pelo
  enunciado. `.gitignore` exclui `*.db`, `logs/` e `.env`. O hook do harness (`scripts/hooks/antes-do-commit.sh`)
  bloqueia `git commit` feito pelo agente se o script encontrar algo.
- A chave da NVD para o OWASP Dependency-Check, se usada, deve ser passada por linha de comando — nunca versionada.

### A3 — Login (Sem problema)
- Mensagem única "Login ou senha inválidos." para login inexistente e senha errada; para login inexistente a
  senha é verificada contra um hash fictício, igualando o tempo de resposta. "Conta desativada" só é informada
  a quem acertou a senha. Quebras de linha no login são neutralizadas antes de ir para o log (evita forjar linhas).
- **SEG-06:** após 5 falhas o login fica bloqueado por 30 s, mesmo com a senha correta.
- Conta desativada não entra (CP-06). Login sem diferenciar maiúsculas e **único** (índice `UNIQUE COLLATE NOCASE`).

### A4 — Permissões (Sem problema)
- Toda operação de serviço chama `Sessao.exigirPerfil(...)` e/ou `ControleAcesso`. A interface esconde abas e
  botões, mas os testes chamam os **controllers diretamente**, sem interface:
  - Tabela de decisão perfil × operação (CP-11..14): apenas o perfil previsto na matriz consegue.
  - Autor não altera/exclui/compartilha/lista mídias de evento de outro autor (CP-15).
  - Administrador **não** obtém conteúdo de evento privado (CP-16).
  - **SEG-03:** sem sessão, nenhuma operação é executada. **SEG-08:** usuário não altera o próprio perfil nem
    desativa a si mesmo; o sistema mantém pelo menos um administrador ativo (`UsuarioServiceTest`).

### A5 — Acesso sem autorização e após revogação (Sem problema)
- **SEG-04:** um visualizador não autorizado chama diretamente `detalhar(id)`, `listar mídias`, `obter
  conteúdo/miniatura` e `preparar arquivo temporário` por **id** — todos recusados; após conceder, funcionam;
  após **revogar**, voltam a ser recusados.
- **SEG-05:** evento inexistente e evento sem permissão retornam a **mesma** mensagem (impede descobrir ids).

### A6 — Injeção de SQL (Sem problema; alertas = falso positivo)
- **SEG-02:** entradas como `admin'--`, `' OR 1=1 --`, `x'; DROP TABLE usuario; --` e `%' OR 1=1 --` em login e
  filtros não autenticam e não retornam dados; ao final, a tabela `usuario` continua íntegra (listagem conferida).
- FindSecBugs apontou `SQL_INJECTION_JDBC` em 11 pontos (repositórios e `Database`). **Revisão manual de cada
  um:** as strings SQL só concatenam **constantes da própria classe** (`SELECT_BASE`, `COLUNAS`, cláusulas fixas
  `AND e.nome LIKE ? ESCAPE '\'`); todo valor do usuário vai por `?`. `Database.inicializarEsquema` executa
  apenas o script embutido no JAR. Curingas do `LIKE` são escapados (`JdbcUtil.padraoContem`).
  Os alertas foram excluídos com justificativa em `config/spotbugs-exclude.xml`.
- Verificação estrutural: `grep -rn "import java.sql" src/main/java/br/edu/prj/eventos/view` → vazio (nenhum SQL na interface).

### A7 — Validação de entrada (Sem problema)
- `Validador`: nome ≤ 120, local ≤ 150, descrição ≤ 4000, login `[A-Za-z0-9._-]{3,40}`, senha 8–128 com letra e
  dígito, datas reais entre 1900 e 2199, rejeição de caracteres de controle. Datas digitadas são analisadas em
  modo estrito (`31/02` é recusado). Testes: `ValidadorTest`, `DatasTest`, CP-17..21.

### A8 — Arquivos, caminhos e mídias (Sem problema; 1 suspeito residual)
- Tipo detectado pela **assinatura binária**; extensão sozinha não basta (CP-24: `.jpg` falso e `.exe` recusados).
- Limites: imagem 10 MB e 40 megapixels (protege contra "bombas de descompressão"), vídeo 50 MB; imagem precisa
  ser decodificada com sucesso.
- **SEG-07:** nome `../../etc/passwd` e similares é higienizado (`ProcessadorMidia.sanitizarNome`); o arquivo
  temporário de reprodução é criado **somente** no `tmp/` da aplicação, com nome gerado (`midia-<id>-*.ext`).
- FindSecBugs `PATH_TRAVERSAL_IN` em `MidiaService` (falso positivo: prefixo numérico + extensão de enum) e em
  `ExportacaoDialog` (aceito: o caminho é escolhido pelo próprio usuário no seletor de arquivos).
- **Suspeito (risco residual, não comprovado):** vídeos são entregues ao player padrão do sistema operacional;
  um vídeo malicioso que explore falha **do player** está fora do controle da aplicação. Mitigação: só autores
  adicionam mídias, formatos são conferidos pela assinatura e o tamanho é limitado. Não há como validar
  completamente o conteúdo de um contêiner de vídeo sem um decodificador.

### A9 — Análise estática: SpotBugs + FindSecBugs (Confirmado — corrigido)
Comando: `mvn -B -Psecurity -DskipTests compile spotbugs:check` (esforço Max, limiar Medium).
Primeira execução: **21 achados**. Classificação:

| Padrão | Local | Classificação | Ação |
|---|---|---|---|
| `OS_OPEN_STREAM` | `AppConfig.carregarInfo` | **Confirmado** (leitor não fechado) | Corrigido: `try-with-resources` no `Reader` |
| `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` | `ExportacaoController.garantirExtensao` | **Confirmado** (`getFileName()` nulo para raiz) | Corrigido: validação com mensagem |
| idem | `FormatoExportacao.porArquivo` | **Confirmado** | Corrigido: retorna `Optional.empty()` |
| idem | `ExportacaoService.exportar` (`getParent()` nulo) | **Confirmado** | Corrigido: `ValidacaoException` |
| idem | `MidiaService.adicionar(Path)` | **Confirmado** | Corrigido: `ValidacaoException` |
| `SQL_INJECTION_JDBC` (11) | repositórios, `Database` | Falso positivo (ver A6) | Excluído com justificativa |
| `PATH_TRAVERSAL_IN` (2) | `MidiaService`, `ExportacaoDialog` | Falso positivo / aceito (ver A8) | Excluído com justificativa |
| `POTENTIAL_XML_INJECTION` | `SobreDialog.lista` | Falso positivo: texto vem de `app.properties` embutido e já é escapado | Escape reforçado (`"`) e excluído |
| `DM_EXIT` | `App` | Aceito: só encerra a JVM se a inicialização falhar, após mostrar o erro | Excluído |

Execução final: **`BugInstance size is 0`** — relatórios em [`relatorios/spotbugs-antes-das-exclusoes.xml`](relatorios/spotbugs-antes-das-exclusoes.xml)
(16 achados restantes após as correções, antes das exclusões) e [`relatorios/spotbugs-final.xml`](relatorios/spotbugs-final.xml).

### A10 — Importação (Sem problema)
- Formato binário com número mágico, versão e **tamanhos limitados** antes de alocar memória (evita arquivo
  forjado pedindo gigabytes). JSON inválido, truncado ou com campos fora das regras gera mensagem clara.
- Importação em **uma transação**: em erro, nada é gravado (`ExportacaoImportacaoIT`). Cada campo e cada mídia
  passam pelas mesmas validações do cadastro manual (inclusive assinatura das mídias).

### A11 — Dependências (CVE: Não verificado; versões: Sem problema)
- Perfil `dependency-check` (OWASP 12.1.9, falha com CVSS ≥ 7) está configurado, mas **não pôde ser executado
  neste ambiente**: o acesso a `services.nvd.nist.gov` é bloqueado pela rede do ambiente de desenvolvimento.
  Isso **não** significa ausência de vulnerabilidades. Para executar:
  `mvn -B -Pdependency-check verify -DskipTests -DnvdApiKey=<sua-chave>` (chave gratuita da NVD, não versionar).
- Verificado offline: árvore de dependências ([`relatorios/arvore-dependencias.txt`](relatorios/arvore-dependencias.txt))
  e atualizações disponíveis (`versions:display-dependency-updates`). Todas as dependências de execução estão
  na versão estável mais recente das suas linhas: sqlite-jdbc 3.55.0.0, flatlaf 3.8, gson 2.15.0, slf4j 2.0.20,
  logback 1.5.21 (linha 1.5, que inclui as correções de segurança publicadas para logback em 2024–2025).
  As únicas versões mais novas sugeridas são pré-lançamentos (alpha/milestone) ou a nova linha 1.6 do logback.
- Superfície: a aplicação não abre portas de rede nem desserializa objetos Java (`ObjectInputStream` não é usado);
  JSON é lido com Gson para classes fixas.

### A12 — Logs e mensagens (Sem problema)
- Logs registram eventos (login bem-sucedido/falho por login, erros), nunca senha, hash ou conteúdo de mídia.
- Erros inesperados aparecem ao usuário como mensagem genérica; o detalhe técnico vai só para o log local.

## 3. Como reproduzir

```bash
mvn -B verify -Dit.test='SegurancaIT,RequisitosCaixaPretaIT'   # A1, A3–A8
mvn -B -Psecurity -DskipTests compile spotbugs:check           # A6, A8, A9
scripts/verificar-segredos.sh                                  # A2
mvn -B -Pdependency-check verify -DskipTests                   # A11 (requer NVD)
```
