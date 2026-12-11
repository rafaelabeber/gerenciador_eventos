# Gerenciador de Eventos

Trabalho de PRJ — Projeto de Sistemas
Integrante: Rafaela Beber Coelho

Aplicação desktop em Java (Swing) com banco SQLite para cadastrar, consultar e compartilhar
eventos com imagens e vídeos. Construída com Maven, em camadas (entities, repositories,
services, controllers, views), desenvolvida com o agente de programação Claude Code.


## 1. Como compilar e executar

Requisito único: Java (JDK) 17 ou mais novo.
Não é preciso instalar o Maven: o projeto traz o Maven Wrapper (mvnw), que o baixa
automaticamente na primeira vez (requer internet).

### Windows

1. Instale o JDK 21 (por exemplo, Temurin: https://adoptium.net).
   Durante a instalação, ative "Set JAVA_HOME variable" e "Add to PATH".

2. Extraia o .zip do trabalho e abra a pasta que contém o arquivo pom.xml.

3. Na barra de endereço do Explorador de Arquivos, digite cmd e tecle Enter.
   Abre um Prompt de Comando já nessa pasta.

4. Compile (na primeira vez leva alguns minutos; deve terminar com BUILD SUCCESS):

       mvnw.cmd -B package -DskipTests

5. Execute:

       java -jar target\app\gerenciador-eventos.jar

### Linux / macOS

    ./mvnw -B package -DskipTests
    java -jar target/app/gerenciador-eventos.jar

### Observações

- Na primeira execução o banco é criado em ~/.gerenciador-eventos/eventos.db
  (no Windows: C:\Users\<usuário>\.gerenciador-eventos\) já com dados de exemplo:
  usuários, eventos, imagens, vídeo e compartilhamentos.
- Para recomeçar do zero: feche o programa e apague o arquivo eventos.db.
- Script de criação do banco: src/main/resources/db/schema.sql
- Erro "'java' não é reconhecido": o JDK não está no PATH; reinstale com as opções do passo 1
  e abra um novo Prompt de Comando.


## 2. Usuários de teste

Senhas fictícias, apenas para demonstração.

    Perfil          Login           Senha        Situação no banco de exemplo
    -------------   -------------   ----------   ---------------------------------------------
    Administrador   admin           Admin@123
    Autor           autor           Autor@123    Ana: 3 eventos (2 compartilhados, 1 privado)
    Autor           autor2          Autor@123    Bruno: 1 evento compartilhado com o Diego
    Visualizador    visualizador    Visual@123   Carla: vê "Viagem à praia" e "Formatura"
    Visualizador    visualizador2   Visual@123   Diego: NÃO vê "Viagem à praia"
    Visualizador    inativo         Visual@123   Conta desativada (login recusado)

Para trocar de usuário, use o botão Sair. Descrição completa: docs/PERSONAS.md


## 3. Perfis e funcionalidades

Administrador
- Cadastra, edita, ativa/desativa e exclui usuários; define o perfil; redefine senhas.
- Lista e filtra usuários por nome, login e perfil.
- Não tem acesso ao conteúdo dos eventos.

Autor
- Cadastra, edita, exclui, lista, ordena e filtra os próprios eventos (nome, período, local).
- Adiciona, visualiza (miniatura e ampliada), reproduz e remove imagens e vídeos.
- Compartilha cada evento com um ou mais visualizadores, vê quem tem acesso e revoga.
- Exporta e importa seus eventos (JSON e binário), menu Dados.
- Não altera nem vê eventos de outros autores.

Visualizador
- Lista e filtra apenas os eventos compartilhados com ele (nome, período, local, autor).
- Abre os detalhes, amplia as imagens e reproduz os vídeos.

Todos os perfis
- Login com senha protegida (hash PBKDF2 com salt) e bloqueio após 5 tentativas erradas.
- Troca da própria senha em "Minha conta" (o perfil não pode ser alterado pelo próprio usuário).
- Confirmação antes de exclusões e revogações.

As permissões são verificadas na camada de serviço, não apenas escondendo botões.


## 4. Mídias, exportação e importação

- Imagens: PNG, JPEG, GIF, BMP — até 10 MB e 40 megapixels.
- Vídeos: MP4, MOV, WEBM, MKV, AVI — até 50 MB (reproduzidos no player do sistema).
- O conteúdo das imagens e dos vídeos é gravado dentro do SQLite (BLOB), com miniatura.
- O formato é validado pelo conteúdo do arquivo, não só pela extensão.
- Exportação/importação: JSON (.json) e binário (.gevt), com eventos, mídias e
  compartilhamentos. A importação é atômica e informa duplicados e erros de leitura.
- Arquivos de exemplo: exemplos/midias/ (para cadastrar) e exemplos/exportacao/ (para importar).


## 5. Testes, cobertura e auditoria

No Windows use mvnw.cmd; no Linux/macOS use ./mvnw.

    mvnw.cmd -B test                      testes unitários
    mvnw.cmd -B verify                    todos os testes + relatório de cobertura
    mvnw.cmd -B -Psecurity -DskipTests compile spotbugs:check
                                          análise estática de segurança
    mvnw.cmd -B -Pdependency-check verify -DskipTests
                                          vulnerabilidades em dependências (requer internet)

Durante o "verify" o teste E2E abre e opera as janelas sozinho; não use o mouse até terminar.
Em Linux sem interface gráfica: xvfb-run -a ./mvnw -B verify

Resultados gerados:
- target/surefire-reports e target/failsafe-reports   resultados dos testes
- target/site/jacoco/index.html                        cobertura (linhas e ramificações)

Última execução: 197 testes, 0 falhas (123 unitários, 17 de integração, 47 de caixa-preta,
8 de segurança, 2 E2E pela interface); cobertura de 85,6% das linhas e 70,4% das ramificações;
análise estática sem achados. Cópia desses relatórios: docs/relatorios/


## 6. Instalador

O instalador do Windows (.msi) foi enviado junto com este trabalho. Ele já inclui o Java:
basta instalar e abrir "GerenciadorEventos" pelo menu Iniciar.

Para gerar novamente (no próprio sistema operacional de destino):

    mvnw.cmd -B -Pinstaller package -DskipTests -Djpackage.type=msi    Windows (requer WiX 3)
    ./mvnw -B -Pinstaller package -DskipTests -Djpackage.type=deb      Linux (requer fakeroot)

O pacote é criado em target/instalador/.


## 7. Conteúdo da entrega

    docs/EVIDENCIAS.md            vídeo e capturas de todas as telas em funcionamento
    docs/evidencias/              vídeo da demonstração (demonstracao.mp4)
    docs/PERSONAS.md              usuários de exemplo e o que cada um demonstra
    docs/ARQUITETURA.md           camadas, classes, relacionamentos e decisões técnicas
    docs/TESTES.md                estratégia, cenários de caixa-preta e análise da cobertura
    docs/AUDITORIA_SEGURANCA.md   auditoria: confirmados, suspeitos, sem problema
    docs/USO_DE_IA.md             uso do agente de IA: tarefas, prompts e decisões
    docs/relatorios/              relatórios reais de testes, cobertura e análise estática
    CLAUDE.md e .claude/skills/   harness e skills do agente (testes, cobertura, auditoria)
    scripts/                      verificação completa, resumo de cobertura, busca de segredos
    exemplos/                     mídias e arquivos de exportação de exemplo
    src/main/java/                código-fonte
    src/test/java/                testes (unitários, integração, caixa-preta, segurança, E2E)
