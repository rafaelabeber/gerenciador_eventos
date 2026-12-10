# Arquitetura

## 1. Visão geral

Aplicação desktop monolítica em camadas, com injeção de dependências manual a partir de uma raiz de
composição (`AppContext`). Cada camada depende apenas das camadas abaixo dela.

```mermaid
flowchart TB
    V["view (Swing)<br/>telas, diálogos, componentes"] --> C["controller<br/>Resultado&lt;T&gt;, Acao"]
    C --> S["service<br/>regras de negócio, permissões,<br/>validação, mídias, exportação"]
    S --> R["repository (interfaces)"]
    R -. implementado por .-> J["repository.jdbc<br/>SQL parametrizado (SQLite)"]
    S --> D["domain<br/>records e enums"]
    C --> D
    V --> D
    J --> DB[("SQLite<br/>eventos.db")]
    A["config.AppContext<br/>(composição)"] --> J & S & C
```

| Camada | Pacote | Responsabilidade | Não pode |
|---|---|---|---|
| Entidades | `domain` | Dados imutáveis (`record`): `Usuario`, `Evento`, `Midia`, `Compartilhamento`, filtros, `Perfil`, `TipoMidia` | depender de outras camadas |
| Repositórios | `repository` / `repository.jdbc` | CRUD e consultas com `PreparedStatement`; transações (`Database` + `TransactionManager`) | conter regra de negócio |
| Serviços | `service` (+ `security`, `midia`, `io`, `exception`) | Regras, validação (`Validador`), **permissões** (`ControleAcesso`, `Sessao`), hash de senha, processamento de mídia, exportação/importação | conhecer Swing |
| Controladores | `controller` | Fachada para a interface: converte datas/texto, chama serviços, devolve `Resultado<T>` com mensagem amigável | conter SQL ou regra de permissão |
| Visões | `view` | Swing/FlatLaf: telas, diálogos, tabelas, galeria | importar `service`, `repository` ou `java.sql` |

Estas regras são checadas por revisão (`grep`, ver skill `auditoria-seguranca`) e estão em `CLAUDE.md`.

## 2. Diagrama de classes (principais)

```mermaid
classDiagram
    direction LR
    class Usuario { <<record>> Long id; String nome; String login; String senhaHash; Perfil perfil; boolean ativo }
    class Evento { <<record>> Long id; String nome; LocalDate data; String local; String descricao; Long autorId; String autorNome }
    class Midia { <<record>> Long id; Long eventoId; TipoMidia tipo; String nomeArquivo; String mimeType; long tamanhoBytes }
    class Compartilhamento { <<record>> Long id; Long eventoId; Long visualizadorId; String visualizadorLogin; LocalDateTime criadoEm }
    class Perfil { <<enum>> ADMINISTRADOR; AUTOR; VISUALIZADOR }
    Usuario "1" --> "*" Evento : autor
    Evento "1" *-- "*" Midia
    Evento "1" *-- "*" Compartilhamento
    Usuario "1" --> "*" Compartilhamento : visualizador
    Usuario --> Perfil

    class Sessao { usuarioAtual(); exigirUsuario(); exigirPerfil(Perfil...) }
    class ControleAcesso { exigirAutoria(eventoId); exigirLeitura(eventoId) }
    class AuthService
    class UsuarioService
    class EventoService
    class MidiaService
    class CompartilhamentoService
    class ContaService
    class ExportacaoService
    EventoService --> ControleAcesso
    MidiaService --> ControleAcesso
    CompartilhamentoService --> ControleAcesso
    ControleAcesso --> Sessao
    AuthService --> PasswordHasher
    AuthService --> LimitadorTentativasLogin
    MidiaService --> ProcessadorMidia
    ExportacaoService --> CodecExportacao
    CodecExportacao <|.. CodecJson
    CodecExportacao <|.. CodecBinario

    class EventoRepository { <<interface>> }
    class JdbcEventoRepository
    EventoRepository <|.. JdbcEventoRepository
    EventoService --> EventoRepository
    JdbcEventoRepository --> Database
```

Os demais repositórios (`UsuarioRepository`, `MidiaRepository`, `CompartilhamentoRepository`) seguem o mesmo
padrão interface → implementação JDBC. Cada serviço tem um controller correspondente
(`EventoController`, `MidiaController`, ...), usado pelas telas.

## 3. Modelo de dados (SQLite)

```mermaid
erDiagram
    usuario ||--o{ evento : "autor_id (RESTRICT)"
    evento ||--o{ midia : "evento_id (CASCADE)"
    evento ||--o{ compartilhamento : "evento_id (CASCADE)"
    usuario ||--o{ compartilhamento : "visualizador_id (CASCADE)"
    usuario { INTEGER id PK; TEXT nome; TEXT login "UNIQUE NOCASE"; TEXT senha_hash; TEXT perfil "CHECK"; INTEGER ativo }
    evento { INTEGER id PK; TEXT nome; TEXT data "ISO-8601"; TEXT local; TEXT descricao; INTEGER autor_id FK }
    midia { INTEGER id PK; INTEGER evento_id FK; TEXT tipo; TEXT nome_arquivo; TEXT mime_type; INTEGER tamanho_bytes; BLOB conteudo; BLOB miniatura }
    compartilhamento { INTEGER id PK; INTEGER evento_id FK; INTEGER visualizador_id FK; TEXT criado_em }
```

- `UNIQUE(evento_id, visualizador_id)` impede compartilhamento duplicado também no banco.
- `PRAGMA foreign_keys = ON` em toda conexão; excluir evento remove mídias e compartilhamentos.
- Script: `src/main/resources/db/schema.sql` (idempotente, `CREATE ... IF NOT EXISTS`).

## 4. Fluxos importantes

**Login.** `LoginFrame` → `AutenticacaoController.entrar` → `AuthService.autenticar`: verifica bloqueio
(`LimitadorTentativasLogin`: 5 falhas → 30 s), busca o login (sem diferenciar maiúsculas), compara a senha
com PBKDF2 em tempo constante (calcula um hash "falso" quando o login não existe, para não revelar quais
logins existem), recusa conta inativa e abre a `Sessao`. A mensagem de erro é sempre a mesma.

**Leitura de evento por visualizador.** `EventoController.detalhar(id)` → `EventoService.detalhar(id)` →
`ControleAcesso.exigirLeitura(id)`: o autor pode; o visualizador só se existir linha em `compartilhamento`;
o administrador não. Evento inexistente e sem permissão produzem a **mesma** mensagem (evita enumeração).
O mesmo controle vale para mídias (`MidiaService.obterConteudo/obterMiniatura/prepararArquivoTemporario`).

**Adicionar mídia.** `MidiaService.adicionar` → `ControleAcesso.exigirAutoria` → `ProcessadorMidia`:
limite de tamanho, assinatura binária, decodificação/dimensões de imagem, miniatura PNG, nome higienizado →
grava BLOBs em transação.

**Reproduzir vídeo.** O conteúdo sai do banco para um arquivo temporário no diretório `tmp/` da aplicação
(nome `midia-<id>-*.ext`, removido ao sair e limpo na próxima inicialização) e é aberto com
`Desktop.open` no player padrão.

**Exportar/importar.** `ExportacaoService` monta um `PacoteExportacao` (eventos do autor, mídias, logins dos
visualizadores) e o serializa via `CodecJson` ou `CodecBinario` num arquivo temporário movido atomicamente
para o destino. A importação valida cada campo com as mesmas regras do cadastro e roda numa única transação.

## 5. Decisões de projeto

| Decisão | Motivo |
|---|---|
| Swing + FlatLaf | Sem dependências nativas, funciona em qualquer SO; FlatLaf dá aparência moderna e ícones SVG. |
| Records imutáveis no domínio | Menos erros de estado; `toString` de `Usuario` oculta o hash. |
| DI manual (`AppContext`) | Projeto pequeno; dispensa framework e deixa a composição explícita e testável. |
| `Resultado<T>` nos controllers | A interface nunca recebe exceção; mensagens padronizadas; testes simples. |
| Transação por `ThreadLocal` em `Database` | Serviços compõem várias operações de repositório atomicamente sem expor `Connection`. |
| Mídias em BLOB no SQLite | Requisito (pontuação extra); backup = um arquivo; mídias sobrevivem à remoção do original. |
| PBKDF2-HMAC-SHA256 (310 000 iterações, salt 16 bytes) | Disponível no JDK (sem dependência), recomendação OWASP. |
| Permissões no serviço | Exigência do enunciado: a interface pode ser contornada; o serviço não. |
| Dados em `~/.gerenciador-eventos` | O instalador não depende de caminhos do desenvolvimento; usuário comum tem permissão de escrita. |

## 6. Interface

Identidade visual própria (paleta azul `#2563EB` / verde-azulado `#0D9488` / laranja `#F97316`, cabeçalhos em
degradê, 27 ícones SVG desenhados para o projeto), splash screen, ícone de aplicativo em todas as resoluções,
diálogo **Sobre** com nome, versão, integrantes e tecnologias. Ações destrutivas pedem confirmação.
Abas exibidas conforme o perfil: Administrador → *Usuários*; Autor → *Meus eventos*;
Visualizador → *Eventos compartilhados*. Capturas em [`img/`](img).
