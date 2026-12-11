# Personas e dados de demonstração

Para demonstrar e testar o sistema foram criadas **seis personas fictícias**, uma ou mais por perfil.
Elas são carregadas automaticamente na primeira execução (classe
[`DadosIniciais`](../src/main/java/br/edu/prj/eventos/config/DadosIniciais.java)) e usadas pelos testes
de caixa-preta, segurança e E2E. **Todas as senhas são fictícias**, existem apenas para demonstração e devem
ser trocadas em uso real.

## Resumo

| Persona | Perfil | Login | Senha | Papel na demonstração |
|---|---|---|---|---|
| Administrador do Sistema | Administrador | `admin` | `Admin@123` | Gerencia contas; **não** vê o conteúdo dos eventos |
| Ana Autora | Autor | `autor` | `Autor@123` | Autora principal: 3 eventos, mídias, compartilha e revoga |
| Bruno Autor | Autor | `autor2` | `Autor@123` | Segundo autor: prova que um autor não mexe nos eventos do outro |
| Carla Visualizadora | Visualizador | `visualizador` | `Visual@123` | Recebe eventos da Ana; perde o acesso quando revogado |
| Diego Visualizador | Visualizador | `visualizador2` | `Visual@123` | Recebe eventos de **dois** autores; **não** vê a "Viagem à praia" |
| Eva Inativa | Visualizador (conta desativada) | `inativo` | `Visual@123` | Prova que conta desativada não consegue entrar |

---

## Administrador do Sistema — `admin`
- **Quem é:** responsável técnico pela instalação.
- **Objetivo:** manter as contas em ordem — criar, editar, desativar, excluir, definir perfis e redefinir senhas.
- **O que vê:** apenas a aba **Usuários**. Não tem acesso automático aos eventos privados dos autores.
- **Cenários que demonstra:** CRUD e filtros de usuários; redefinição de senha; desativação de conta (Eva);
  não conseguir abrir eventos de terceiros; não poder rebaixar o próprio perfil nem desativar a si mesmo.

## Ana Autora — `autor`
- **Quem é:** estudante que registra os eventos da turma e da família.
- **Objetivo:** guardar fotos e vídeos dos eventos e mostrar só para quem ela escolher.
- **Eventos dela:**

| Evento | Data | Local | Mídias | Compartilhado com |
|---|---|---|---|---|
| Viagem à praia | 15/01/2026 | Florianópolis - SC | 2 imagens (pôr do sol, mar) + 1 vídeo (chegada) | Carla |
| Formatura do curso | 18/12/2026 | Auditório Central | 1 imagem (beca) | Carla e Diego |
| Reunião de planejamento | 05/11/2026 | Sala 12 | — | ninguém (**privado**) |

- **Cenários que demonstra:** criar/editar/excluir eventos; adicionar, ampliar e remover mídias; compartilhar,
  ver quem tem acesso e revogar; exportar e importar seus eventos (JSON e binário).

## Bruno Autor — `autor2`
- **Quem é:** organizador de eventos esportivos.
- **Evento dele:** *Corrida de rua 10 km* — 20/09/2026, Parque da Cidade, 1 imagem (largada), compartilhado com Diego.
- **Cenários que demonstra:** separação entre autores — Bruno não edita, exclui, compartilha nem vê as mídias
  dos eventos da Ana (e vice-versa); um visualizador pode receber eventos de autores diferentes.

## Carla Visualizadora — `visualizador`
- **Quem é:** familiar e colega de turma da Ana.
- **O que vê:** *Viagem à praia* e *Formatura do curso* (ambos da Ana).
- **Cenários que demonstra:** listar e filtrar eventos compartilhados, abrir detalhes, ampliar imagens e
  reproduzir o vídeo; **após a revogação**, o evento desaparece e o acesso direto é negado.

## Diego Visualizador — `visualizador2`
- **Quem é:** colega de turma e corredor amador.
- **O que vê:** *Formatura do curso* (da Ana) e *Corrida de rua 10 km* (do Bruno).
- **Cenários que demonstra:** recebe eventos de **dois autores** (filtro por autor); **não** vê a
  *Viagem à praia*, que só foi compartilhada com a Carla — é o "outro visualizador sem acesso" do roteiro.

## Eva Inativa — `inativo`
- **Quem é:** ex-integrante cuja conta foi desativada pelo administrador.
- **Cenário que demonstra:** mesmo com a senha correta, o login é recusado ("Conta desativada").

---

## Matriz persona × evento (quem enxerga o quê)

| Evento (autor) | admin | Ana | Bruno | Carla | Diego | Eva |
|---|:-:|:-:|:-:|:-:|:-:|:-:|
| Viagem à praia (Ana) | — | ✏️ dona | — | 👁️ | — | — |
| Formatura do curso (Ana) | — | ✏️ dona | — | 👁️ | 👁️ | — |
| Reunião de planejamento (Ana) | — | ✏️ dona | — | — | — | — |
| Corrida de rua 10 km (Bruno) | — | — | ✏️ dono | — | 👁️ | — |

✏️ = cria, edita, exclui, gerencia mídias e compartilhamentos · 👁️ = somente visualiza · — = sem acesso

## Roteiro rápido com as personas
1. `admin` → aba Usuários: filtre por perfil, crie um usuário, redefina uma senha.
2. `autor` (Ana) → crie um evento, adicione mídias (exemplos em [`exemplos/midias/`](../exemplos/midias)) e
   compartilhe **só** com `visualizador` (Carla).
3. `visualizador` (Carla) → o evento aparece; abra detalhes, imagens e vídeo.
4. `visualizador2` (Diego) → o evento **não** aparece.
5. `autor` (Ana) → revogue; `visualizador` (Carla) → o evento sumiu.
6. `inativo` (Eva) → login recusado.

Evidências desse roteiro (vídeo e capturas): [`EVIDENCIAS.md`](EVIDENCIAS.md).
