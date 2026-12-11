# Evidências de funcionamento

Registro do sistema em execução real. O vídeo e as capturas foram gerados em **11/12/2026** pelo teste E2E
[`FluxoCompartilhamentoE2E`](../src/test/java/br/edu/prj/eventos/e2e/FluxoCompartilhamentoE2E.java), que
abre a aplicação de verdade e a opera com mouse e teclado (AssertJ Swing), usando as
[personas de demonstração](PERSONAS.md). Resultado da execução: **2 testes, 0 falhas — BUILD SUCCESS**.

> Gravação feita numa tela virtual Linux (Xvfb), sem gerenciador de janelas: por isso as janelas aparecem
> sem barra de título sobre fundo preto. No Windows/macOS/Linux com área de trabalho elas aparecem normalmente.

## Vídeo da demonstração

[![Vídeo da demonstração — clique para abrir](evidencias/demonstracao-capa.png)](evidencias/demonstracao.mp4)

[`evidencias/demonstracao.mp4`](evidencias/demonstracao.mp4) — 80 s, velocidade reduzida para 60%.

| Trecho | O que acontece |
|---|---|
| Início | `admin` vê a lista de usuários, filtra por perfil, abre o cadastro de usuário e a tela **Sobre** |
| Meio | `autor` (Ana) abre a galeria de mídias da *Viagem à praia* e amplia uma imagem |
| | Tentativa de login com senha errada → mensagem "Login ou senha inválidos." |
| | Ana cria o evento *Show de formatura E2E* e o **compartilha** com a Carla |
| | `visualizador` (Carla) vê o evento em *Eventos compartilhados* e abre os detalhes |
| | `visualizador2` (Diego), que não recebeu o compartilhamento, **não** vê o evento |
| Fim | Ana **revoga** o acesso; Carla entra de novo e o evento **não aparece mais** |

## Capturas de tela

### 1. Login com senha inválida
Mensagem genérica, que não revela se o login existe.

![Login inválido](img/01-login-invalido.png)

### 2. Cadastro de evento (Autor)
Nome, data, local obrigatórios; descrição opcional; o autor vem da sessão.

![Cadastro de evento](img/02-cadastro-evento.png)

### 3. Meus eventos (Autor)
Lista com filtros por nome, período e local, e ações do autor.

![Meus eventos](img/03-meus-eventos.png)

### 4. Compartilhamento
Visualizadores disponíveis × pessoas autorizadas; conceder e revogar.

![Compartilhamento](img/04-compartilhamento.png)

### 5. Eventos compartilhados (Visualizador)
A Carla vê apenas os eventos compartilhados com ela, de qualquer autor.

![Eventos compartilhados](img/05-eventos-compartilhados.png)

### 6. Usuários (Administrador)
Filtros por nome, login e perfil; ativar/desativar, redefinir senha, excluir.

![Usuários](img/06-usuarios-admin.png)

### 7. Cadastro de usuário (Administrador)

![Cadastro de usuário](img/07-cadastro-usuario.png)

### 8. Sobre
Nome, versão, integrantes e tecnologias.

![Sobre](img/08-sobre.png)

### 9. Mídias do evento
Miniaturas das imagens (guardadas no SQLite) e lista de vídeos; adicionar, ampliar, reproduzir, remover.

![Mídias do evento](img/09-midias-evento.png)

### 10. Imagem ampliada

![Imagem ampliada](img/10-imagem-ampliada.png)

### 11. Detalhes do evento

![Detalhes do evento](img/11-detalhes-evento.png)

### 12. Minha conta
Qualquer usuário altera a própria senha (não o perfil).

![Minha conta](img/12-minha-conta.png)

### 13. Aplicação instalada pelo pacote `.deb`
Executada a partir do instalador, fora da pasta do projeto.

![Instalador](img/00-instalador-deb-login.png)

## Outras evidências

| Evidência | Onde |
|---|---|
| Resultado de todos os testes (197, 0 falhas) | [`TESTES.md`](TESTES.md) e [`relatorios/testes/`](relatorios/testes) |
| Cobertura JaCoCo (85,6% linhas / 70,4% ramificações) | [`relatorios/jacoco/index.html`](relatorios/jacoco/index.html) |
| Auditoria de segurança | [`AUDITORIA_SEGURANCA.md`](AUDITORIA_SEGURANCA.md) |
| Arquivos de exportação (JSON e binário) | [`../exemplos/exportacao/`](../exemplos/exportacao) |
| Instalador do Windows (`.msi` e `.zip`) | GitHub → *Actions* → *Instalador Windows* → *Artifacts* |
