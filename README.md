# Gerenciador de Eventos

Aplicação **desktop em Java** (Swing + FlatLaf) com banco **SQLite** para cadastrar, organizar, consultar e
compartilhar eventos com imagens e vídeos. Trabalho da disciplina PRJ — Projeto de Sistemas.

## ▶️ Veja funcionando: vídeo de demonstração

**O sistema foi executado de verdade e gravado.** Clique na imagem para assistir ao vídeo (80 s):

[![Clique para assistir ao vídeo de demonstração](docs/evidencias/demonstracao-capa.png)](docs/evidencias/demonstracao.mp4)

No vídeo, com os usuários de demonstração:
1. o **administrador** gerencia os usuários e abre a tela *Sobre*;
2. a **autora (Ana)** abre as fotos e o vídeo de um evento, cria um evento novo e o **compartilha** com a Carla;
3. a **visualizadora (Carla)** vê o evento compartilhado e seus detalhes;
4. o **outro visualizador (Diego)**, sem permissão, **não** vê o evento;
5. a autora **revoga** o acesso e o evento some para a Carla.

| Quer ver… | Onde |
|---|---|
| 🎬 Vídeo + **13 capturas de todas as telas**, com explicação de cada uma | [`docs/EVIDENCIAS.md`](docs/EVIDENCIAS.md) |
| 👥 **Personas** (usuários de exemplo): quem é cada um, login/senha, o que pode ver | [`docs/PERSONAS.md`](docs/PERSONAS.md) |
| ✅ Resultado dos **197 testes** (0 falhas) e cobertura de 85,6% | [`docs/TESTES.md`](docs/TESTES.md) |
| 🔒 Auditoria de segurança | [`docs/AUDITORIA_SEGURANCA.md`](docs/AUDITORIA_SEGURANCA.md) |
| 📦 Exemplos de imagens, vídeo e arquivos de exportação | [`exemplos/`](exemplos) |

**Para testar você mesmo:** compile e execute (seção [2](#2-compilar-e-executar)) e entre com
`admin` / `Admin@123`, `autor` / `Autor@123` ou `visualizador` / `Visual@123` — o banco já vem com eventos,
fotos, vídeo e compartilhamentos de exemplo.

---

| Perfil | Pode |
|---|---|
| **Administrador** | Cadastrar, editar, desativar/ativar, excluir e listar usuários (filtros por nome, login e perfil); definir perfis; redefinir senhas. **Não** vê o conteúdo privado dos eventos. |
| **Autor** | CRUD dos **próprios** eventos; filtros e ordenação; adicionar/ver/remover imagens e vídeos; compartilhar com visualizadores, ver quem tem acesso e revogar; exportar/importar seus eventos. |
| **Visualizador** | Listar e filtrar **apenas** eventos compartilhados com ele; abrir detalhes; ver imagens ampliadas e reproduzir vídeos. |

As permissões são verificadas na **camada de serviço** (não só escondendo botões): uma chamada direta a um
serviço sem permissão é recusada (ver `SegurancaIT` e `RequisitosCaixaPretaIT`).

---

## 1. Requisitos

| Item | Versão |
|---|---|
| JDK | 17 ou superior (testado com 21) |
| Maven | 3.8 ou superior (testado com 3.9.11) |
| Sistema | Windows, Linux ou macOS com interface gráfica |
| Opcional (testes E2E em servidor sem tela) | `xvfb` (`xvfb-run`) |
| Opcional (instalador) | `jpackage` (vem no JDK); `fakeroot` p/ `.deb`; WiX 3 p/ `.msi`/`.exe` |

Dependências (baixadas pelo Maven): `sqlite-jdbc`, `flatlaf`/`flatlaf-extras`, `gson`, `slf4j`+`logback`.
Testes: JUnit 6 (Jupiter), Mockito, AssertJ, AssertJ Swing, JaCoCo. Auditoria: SpotBugs + FindSecBugs, OWASP Dependency-Check.

## 2. Compilar e executar

Só é preciso ter o **JDK 17 ou mais novo** instalado. O Maven **não** precisa ser instalado: o projeto traz o
Maven Wrapper (`mvnw` / `mvnw.cmd`), que baixa o Maven sozinho na primeira vez (precisa de internet).

### Windows (passo a passo)
1. Instale o JDK 21 (por exemplo, Eclipse Temurin em https://adoptium.net), marcando a opção
   **"Set JAVA_HOME variable"** durante a instalação.
2. Abra um **novo** Prompt de Comando e confira: `java -version` (deve mostrar 17 ou mais).
3. Baixe o código: no GitHub, **Code → Download ZIP** e extraia
   (ou `git clone https://github.com/rafaelabeber/gerenciador_eventos.git`).
4. Entre na pasta extraída (a que contém `pom.xml`): `cd caminho\da\pasta\gerenciador_eventos`
5. Compile: `mvnw.cmd -B package -DskipTests`  → deve terminar com **BUILD SUCCESS**.
6. Execute: `java -jar target\app\gerenciador-eventos.jar`

### Linux / macOS
```bash
./mvnw -B package -DskipTests
```

```bash
java -jar target/app/gerenciador-eventos.jar
```

Com o Maven já instalado, `mvn` funciona no lugar de `mvnw`. Sem gerar o JAR: `./mvnw -B compile exec:java`.

### Problemas comuns
| Mensagem | Causa e solução |
|---|---|
| `'java' não é reconhecido...` | JDK não instalado ou fora do PATH: reinstale marcando "Add to PATH" / "Set JAVA_HOME" e abra um novo terminal. |
| `JAVA_HOME not found` / `JAVA_HOME is set to an invalid directory` | Defina `JAVA_HOME` apontando para a pasta do JDK (ex.: `C:\Program Files\Eclipse Adoptium\jdk-21...`). |
| `'mvn' não é reconhecido...` | Use `mvnw.cmd` (Windows) ou `./mvnw` (Linux/macOS) em vez de `mvn`. |
| `release version 17 not supported` / `Detected JDK version ... is not in the allowed range` | O JDK é antigo (ex.: 8 ou 11): instale o 17+ e confira `java -version` e `JAVA_HOME`. |
| `The goal you specified requires a project... no POM` | O terminal não está na pasta que contém `pom.xml`. |
| Erro de download (`Could not transfer artifact`) | Sem internet ou bloqueado por proxy/rede da instituição: tente outra rede. |
| Falha em testes ao rodar sem `-DskipTests` | Rode com `-DskipTests` para só compilar; os testes estão descritos na seção 5. |

Na primeira execução o banco é criado em `~/.gerenciador-eventos/eventos.db` e **populado com dados de
demonstração** (usuários, eventos, imagens, vídeo e compartilhamentos). Opções:

| Opção | Efeito |
|---|---|
| `-Deventos.dataDir=/caminho` ou variável `EVENTOS_DATA_DIR` | Outro diretório de dados (banco, `logs/`, `tmp/`) |
| `-Deventos.demo=false` | Não carrega dados de demonstração (cria só o administrador) |

Para recomeçar do zero, feche a aplicação e apague `~/.gerenciador-eventos/eventos.db`.
Scripts SQL de criação: [`src/main/resources/db/schema.sql`](src/main/resources/db/schema.sql); carga
de demonstração: [`DadosIniciais`](src/main/java/br/edu/prj/eventos/config/DadosIniciais.java).

### Credenciais de teste (fictícias, somente para demonstração)

Perfis detalhados como personas em [`docs/PERSONAS.md`](docs/PERSONAS.md).

| Perfil | Login | Senha | Observação |
|---|---|---|---|
| Administrador | `admin` | `Admin@123` | |
| Autor | `autor` | `Autor@123` | Ana — 3 eventos com mídias, 2 compartilhados |
| Autor | `autor2` | `Autor@123` | Bruno — 1 evento compartilhado com Diego |
| Visualizador | `visualizador` | `Visual@123` | Carla — vê "Viagem à praia" e "Formatura" |
| Visualizador | `visualizador2` | `Visual@123` | Diego — vê "Formatura" e "Corrida de rua"; **não** vê "Viagem à praia" |
| Visualizador (inativo) | `inativo` | `Visual@123` | Conta desativada: login recusado |

> Altere essas senhas em uso real (menu **Conta → Minha conta**). Nenhuma credencial real, token ou segredo
> está no repositório (verificado por `scripts/verificar-segredos.sh`).

### Roteiro sugerido de verificação (mesmo roteiro do professor)
1. Entre como `admin` → aba **Usuários**: crie, edite, filtre, desative e redefina senha.
2. Saia (**Sair**) e entre como `autor` → **Novo evento** → **Mídias** → adicione imagens/vídeos
   (há exemplos em [`exemplos/midias/`](exemplos/midias)).
3. **Compartilhar** com `visualizador` (não com `visualizador2`).
4. Entre como `visualizador` → **Eventos compartilhados** → **Detalhes**: veja imagens e reproduza vídeos.
5. Entre como `visualizador2`: o evento não aparece.
6. Volte como `autor`, **revogue**; como `visualizador`, o evento some.
7. Feche e reabra: tudo continua salvo (o banco fica fora da pasta do projeto).

## 3. Mídias: formatos e limites

As mídias são gravadas **como BLOB dentro do SQLite** (tabela `midia`), junto com uma miniatura PNG, e não
dependem dos arquivos originais após o cadastro.

| Tipo | Formatos | Tamanho máximo | Outras regras |
|---|---|---|---|
| Imagem | PNG, JPEG, GIF, BMP | 10 MB | até 40 megapixels; precisa ser decodificável |
| Vídeo | MP4, MOV, WEBM, MKV, AVI | 50 MB | reproduzido no player padrão do sistema |

O formato é conferido pela **assinatura binária** (bytes iniciais), não só pela extensão: um `.png` que
não é PNG é recusado. Nomes de arquivo são higienizados (sem caminhos ou caracteres de controle).

## 4. Exportação e importação

Menu **Dados** (perfil Autor). Dois formatos, ambos com eventos, mídias (conteúdo completo) e
compartilhamentos:

| Formato | Extensão | Conteúdo |
|---|---|---|
| Texto (JSON) | `.json` | legível; mídias em Base64 |
| Binário | `.gevt` | `GEVT` + versão + registros com tamanho prefixado (`DataOutputStream`) |

Importação: tudo ou nada (transação); ids são regenerados e relações refeitas; compartilhamentos são
religados pelo **login** do visualizador (avisos se ele não existir); eventos iguais (nome+data+local) são
ignorados com aviso; arquivos corrompidos/truncados geram mensagem clara sem alterar o banco.
Exemplos gerados a partir dos dados de demonstração: [`exemplos/exportacao/`](exemplos/exportacao).

## 5. Testes, cobertura e auditoria

| Objetivo | Comando |
|---|---|
| Unitários | `mvn -B test` |
| Todos (unit + integração + caixa-preta + segurança + E2E) + JaCoCo | `mvn -B verify` (com tela) |
| Idem em servidor sem tela | `xvfb-run -a -s "-screen 0 1366x850x24" mvn -B verify` |
| Análise estática de segurança | `mvn -B -Psecurity -DskipTests compile spotbugs:check` |
| Vulnerabilidades em dependências (precisa de internet/NVD) | `mvn -B -Pdependency-check verify -DskipTests` |
| Segredos no repositório | `scripts/verificar-segredos.sh` |
| Tudo + resumo | `scripts/verificar.sh` → `target/verificacao.md` |

Relatórios: `target/surefire-reports`, `target/failsafe-reports`, **cobertura em
`target/site/jacoco/index.html`**, capturas do E2E em `target/e2e-screenshots`.
Cópias da última execução real estão em [`docs/relatorios/`](docs/relatorios).

Resultado da última execução: **197 testes, 0 falhas** (123 unitários + 74 de integração/caixa-preta/
segurança/E2E); cobertura **85,6% de linhas** e **70,4% de ramificações**; SpotBugs/FindSecBugs **0 achados**
após correções. Detalhes em [`docs/TESTES.md`](docs/TESTES.md) e
[`docs/AUDITORIA_SEGURANCA.md`](docs/AUDITORIA_SEGURANCA.md).

## 6. Instalador

```bash
mvn -B -Pinstaller package -DskipTests -Djpackage.type=deb   # Linux (.deb) – requer fakeroot
mvn -B -Pinstaller package -DskipTests -Djpackage.type=msi   # Windows (.msi) – requer WiX 3
mvn -B -Pinstaller package -DskipTests -Djpackage.type=dmg   # macOS (.dmg)
mvn -B -Pinstaller package -DskipTests                       # pasta executável (app-image), qualquer SO
```

Saída em `target/instalador/`. O pacote embute o runtime Java (o computador de destino não precisa de Java),
cria atalho no menu e usa o ícone próprio. Os dados ficam em `~/.gerenciador-eventos`, independente do local
de instalação. Testado: `.deb` gerado e executado em Linux (captura acima).
Instalar no Debian/Ubuntu: `sudo apt install ./target/instalador/gerenciadoreventos_1.0.0_amd64.deb`.

**Windows sem precisar de máquina Windows:** o workflow [`.github/workflows/instalador-windows.yml`](.github/workflows/instalador-windows.yml)
gera, a cada push (ou manualmente em *Actions → Instalador Windows → Run workflow*), o instalador `.msi` e uma
versão portátil `.zip`. Baixe em *Actions* → execução mais recente → *Artifacts* → `gerenciador-eventos-windows`.

## 7. Documentação

| Documento | Conteúdo |
|---|---|
| [`docs/ARQUITETURA.md`](docs/ARQUITETURA.md) | Camadas, classes, relacionamentos, modelo de dados, decisões |
| [`docs/TESTES.md`](docs/TESTES.md) | Estratégia, cenários de caixa-preta, resultados e interpretação da cobertura |
| [`docs/AUDITORIA_SEGURANCA.md`](docs/AUDITORIA_SEGURANCA.md) | Auditoria (confirmado / suspeito / sem problema) e como cada conclusão foi obtida |
| [`docs/USO_DE_IA.md`](docs/USO_DE_IA.md) | Registro do uso de agente de IA: ferramentas, tarefas delegadas, prompts, decisões |
| [`CLAUDE.md`](CLAUDE.md) e [`.claude/`](.claude) | Harness do agente e skills (testes, cobertura, auditoria, caixa-preta, instalador) |
| [`docs/EVIDENCIAS.md`](docs/EVIDENCIAS.md) | **Vídeo e capturas do sistema funcionando** (roteiro completo de compartilhamento e revogação) |
| [`docs/PERSONAS.md`](docs/PERSONAS.md) | Personas de demonstração: quem é cada usuário, o que vê e que cenário demonstra |
| [`docs/img/`](docs/img) | Capturas de tela das telas (geradas pelo teste E2E) |

## 8. Estrutura

```
src/main/java/br/edu/prj/eventos
├── App.java                 ponto de entrada (splash → login)
├── config/                  configuração, composição de dependências, dados de demonstração
├── domain/                  entidades (records) e enums
├── repository/              interfaces de persistência
│   └── jdbc/                implementação SQLite (único lugar com SQL)
├── service/                 regras de negócio e permissões
│   ├── security/ midia/ io/ exception/
├── controller/              fachada para a interface (Resultado<T>)
└── view/                    Swing: telas, diálogos, componentes, tema, ícones
src/test/java/...            unitários, integracao, caixapreta, seguranca, e2e
```

## 9. Integrantes

- Rafaela Beber Coelho

A lista é exibida na tela **Sobre** e fica em `src/main/resources/app.properties` (`app.integrantes`, nomes separados por ";").
