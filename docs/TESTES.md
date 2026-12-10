# Testes

## 1. Estratégia e comandos

| Nível | Onde | Ferramentas | Executado por | Banco |
|---|---|---|---|---|
| Unitário | `src/test/java/**/*Test.java` | JUnit 6, Mockito, AssertJ | Surefire (`mvn test`) | mocks / nenhum |
| Integração | `integracao/*IT.java` | JUnit + SQLite real | Failsafe (`mvn verify`) | SQLite em `@TempDir` |
| Caixa-preta (requisitos) | `caixapreta/RequisitosCaixaPretaIT.java` | `@ParameterizedTest`, `@Nested` | Failsafe | SQLite em `@TempDir` com dados demo |
| Segurança | `seguranca/SegurancaIT.java` | JUnit | Failsafe | SQLite em `@TempDir` |
| E2E (interface gráfica) | `e2e/FluxoCompartilhamentoE2E.java` | AssertJ Swing (robô de teclado/mouse) | Failsafe (requer display ou `xvfb-run`) | SQLite em `@TempDir` |

```bash
mvn -B test                                                     # só unitários
xvfb-run -a -s "-screen 0 1366x850x24" mvn -B verify            # todos + JaCoCo (servidor sem tela)
mvn -B verify                                                   # todos, em máquina com tela
mvn -B verify -Dit.test=RequisitosCaixaPretaIT                  # um conjunto
```

Isolamento: `support/AmbienteTeste` cria um `AppContext` completo apontando para um diretório temporário
(com ou sem dados de demonstração) e permite **reabrir** o mesmo banco para testar persistência. Os testes
usam um `PasswordHasher` com menos iterações apenas por velocidade; a aplicação usa 310 000.

## 2. Resultado da última execução

Comando: `xvfb-run -a -s "-screen 0 1366x850x24" mvn -B clean verify -Psecurity` em 10/12/2026
(Linux, JDK 21, Maven 3.9.11). **BUILD SUCCESS.** Relatórios brutos: [`relatorios/testes/`](relatorios/testes).

| Conjunto | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| Unitários (14 classes) | 123 | 0 | 0 | 0 |
| Integração (`RepositoriosIT` 8, `FluxoServicosIT` 4, `ExportacaoImportacaoIT` 5) | 17 | 0 | 0 | 0 |
| Caixa-preta (`RequisitosCaixaPretaIT`) | 47 | 0 | 0 | 0 |
| Segurança (`SegurancaIT`) | 8 | 0 | 0 | 0 |
| E2E Swing (`FluxoCompartilhamentoE2E`) | 2 | 0 | 0 | 0 |
| **Total** | **197** | **0** | **0** | **0** |

Unitários por classe: `ValidadorTest` 23, `UsuarioServiceTest` 13, `FormatoMidiaTest` 13, `DatasTest` 12,
`ProcessadorMidiaTest` 11, `EventoServiceTest` 9, `ControllersTest` 9, `CodecsTest` 7, `AuthServiceTest` 6,
`CompartilhamentoServiceTest` 6, `PasswordHasherTest` 6, `ContaServiceTest` 3, `SessaoTest` 3,
`LimitadorTentativasLoginTest` 2 (contagem inclui cada caso de testes parametrizados).

### E2E pela interface gráfica

`FluxoCompartilhamentoE2E` dirige a aplicação real com mouse e teclado:

1. **Fluxo principal:** login inválido (mensagem) → login `autor` → **criar evento** pelo formulário →
   abrir **Compartilhar** e **conceder** a `visualizador` → sair → login `visualizador` → o evento aparece
   em *Eventos compartilhados* → abrir detalhes → sair → login `autor` → **revogar** → sair → login
   `visualizador` → o evento **não** aparece mais.
2. **Telas administrativas e mídias:** `admin` filtra a lista de *Usuários* por perfil e abre o cadastro de
   usuário; abre *Ajuda → Sobre*; `autor` abre a galeria de um evento (2 imagens e 1 vídeo), amplia uma
   imagem, abre os detalhes do evento e *Minha conta*.

Cada passo salva uma captura em `target/e2e-screenshots/` (cópias em [`img/`](img)).

## 3. Cenários de caixa-preta (derivados do enunciado)

Técnicas: **partição de equivalência (PE)**, **valores-limite (VL)** e **tabela de decisão (TD)**.
Os testes usam só a API pública (controllers), sem olhar SQL ou implementação.

| ID | Requisito | Técnica | Entrada | Esperado | Resultado |
|---|---|---|---|---|---|
| CP-01 | 3.1 Login | PE | `admin` / `Admin@123` | acesso concedido | ✅ |
| CP-02 | 3.1 Login | PE | senha com caixa diferente (`admin@123`) | recusado | ✅ |
| CP-03 | 3.1 Login | PE | login ou senha vazios | recusado | ✅ |
| CP-04 | 3.1 Login | PE | login inexistente | recusado, mesma mensagem | ✅ |
| CP-05 | 3.1 Login | PE | `' OR '1'='1` em login e senha | recusado | ✅ |
| CP-06 | 3.1 / 2.1 | PE | conta desativada | recusado | ✅ |
| CP-07 | 3.1 Login único | PE | cadastrar `autor` e `AUTOR` de novo | "já está em uso" | ✅ |
| CP-08 | 3.1 Senha | VL/PE | `abc1234` (7), `abcd1234` (8), só letras, só dígitos | só `abcd1234` aceita | ✅ |
| CP-09 | 3.1 Própria senha | PE | troca a senha | antiga deixa de funcionar, nova funciona | ✅ |
| CP-10 | 2.1 Admin | PE | desativar conta / redefinir senha | usuário não entra / entra com a nova | ✅ |
| CP-11 | 2.4 Matriz | TD | gerenciar usuários × {admin, autor, visualizador} | só admin | ✅ |
| CP-12 | 2.4 Matriz | TD | criar evento × perfis | só autor | ✅ |
| CP-13 | 2.4 Matriz | TD | listar "meus eventos" × perfis | só autor | ✅ |
| CP-14 | 2.4 Matriz | TD | listar compartilhados × perfis | só visualizador | ✅ |
| CP-15 | 2.4 Autoria | PE | autor edita/exclui/compartilha/lista mídias de evento de outro autor | recusado, evento intacto | ✅ |
| CP-16 | 2.1 Privacidade | PE | admin abre detalhes/mídias de evento privado | recusado | ✅ |
| CP-17 | 3.2 Evento | PE | nome vazio ou só espaços; local vazio; data vazia | recusado | ✅ |
| CP-18 | 3.2 Data | VL | `31/02/2026` | recusado | ✅ |
| CP-19 | 3.2 Data | VL | `29/02/2028` (bissexto) | aceito | ✅ |
| CP-20 | 3.2 Data | VL | `01/01/1900` / `31/12/1899` | aceito / recusado | ✅ |
| CP-21 | 3.2 Nome | VL | 120 / 121 caracteres | aceito / recusado | ✅ |
| CP-22 | 3.2 CRUD | PE | criar, editar, reabrir o banco, excluir | persistido; autor = usuário logado | ✅ |
| CP-23 | 3.2 Filtros | PE | nome parcial, período, local; período invertido | resultados corretos; invertido recusado | ✅ |
| CP-24 | 3.3 Mídias | PE | PNG + JPEG + MP4 válidos, `.exe`, `.jpg` falso | 3 aceitas; 2 recusadas com motivo | ✅ |
| CP-25 | 3.4 Privado | PE | evento não compartilhado | não aparece para visualizadores | ✅ |
| CP-26 | 3.4 Vários autores | PE | visualizador recebe de Ana e Bruno; filtro por autor | lista os dois; filtro funciona | ✅ |
| CP-27 | 3.4 Regras | PE | compartilhar com autor/admin; compartilhar duas vezes | recusado | ✅ |
| CP-28 | 3.4 Revogação | PE | revogar e consultar detalhes/mídias | acesso negado | ✅ |
| CP-29 | 2.1 Usuários | PE | CRUD + filtros por nome, login e perfil | correto | ✅ |
| CP-30 | 2.1 Integridade | PE | excluir autor que tem eventos | recusado ("desative") | ✅ |

## 4. Cobertura (JaCoCo)

Unitários + integração + E2E somados (`jacoco-total.exec`). Relatório HTML: [`relatorios/jacoco/index.html`](relatorios/jacoco/index.html);
tabela completa: [`relatorios/cobertura.md`](relatorios/cobertura.md).

| Métrica | Cobertas / total | % |
|---|---:|---:|
| **Linhas** | 2180 / 2547 | **85,6%** |
| **Ramificações** | 513 / 729 | **70,4%** |

| Camada | Linhas | Ramificações |
|---|---:|---:|
| `controller` | 99% | 93% |
| `repository.jdbc` | 98% | 89% |
| `service` | 96% | 86% |
| `service.io` (exportação) | 99% | 81% |
| `service.midia` | 95% | 85% |
| `service.security` | 95% | 94% |
| `view` (todas) | 75–78% | 35–73% |
| `App` (inicialização) | 0% | 0% |

### Interpretação — o que não está testado e por quê

- **Regras de negócio estão bem cobertas** (≥ 95% de linhas em serviços, repositórios e controllers;
  ≥ 86% de ramificações). As ramificações restantes são principalmente `catch` de `IOException`/`SQLException`
  inesperadas (ex.: disco cheio durante exportação), difíceis de provocar sem injeção de falhas.
- **`App` e `SplashScreen` (0%)**: ponto de entrada e tela de abertura; os testes criam o `AppContext`
  diretamente. Verificados manualmente e pela execução do instalador (captura `img/00-instalador-deb-login.png`).
- **`ExportacaoDialog` e `RedefinirSenhaDialog` (0%)**: o E2E não percorre esses diálogos (usam
  `JFileChooser`, frágil de automatizar). A lógica por trás deles **está** coberta: `ExportacaoImportacaoIT`,
  `CodecsTest`, `ControllersTest` e `RequisitosCaixaPretaIT` (redefinição de senha).
- **`GaleriaMidiasPanel` (59%)**: falta o caminho de "reproduzir vídeo" (abre o player do sistema via
  `Desktop`, indisponível no Xvfb) e de adicionar arquivo pelo seletor. A preparação do arquivo temporário é
  testada em `SegurancaIT` (SEG-07) e `FluxoServicosIT`.
- **Ramificações baixas na `view` (35–40%)**: tratam estados como "nenhuma linha selecionada", cancelamento
  de confirmação e mensagens de erro. Riscos baixos, pois a regra fica no serviço.
- **`config` (45% de ramificações)**: alternativas de configuração (variável de ambiente × propriedade ×
  padrão) — apenas uma é exercitada por execução.

Conclusão: as partes que implementam requisitos e segurança estão cobertas por testes de comportamento; as
lacunas concentram-se em código de interface e de inicialização, verificados por E2E/capturas e manualmente.
