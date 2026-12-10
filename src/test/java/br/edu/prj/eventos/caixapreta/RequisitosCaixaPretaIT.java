package br.edu.prj.eventos.caixapreta;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.support.AmbienteTeste;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Testes de caixa-preta: cenários derivados exclusivamente do enunciado (seções 2 e 3), exercitados
 * pela fronteira pública da aplicação (controllers, os mesmos usados pelas telas), sem depender da
 * estrutura interna. Cada caso indica o requisito (RF) que verifica — ver docs/TESTES.md.
 */
@DisplayName("Caixa-preta: requisitos do enunciado")
class RequisitosCaixaPretaIT {

    @TempDir
    Path dir;
    AmbienteTeste amb;
    AppContext app;

    @BeforeEach
    void iniciar() {
        amb = AmbienteTeste.comDemo(dir);
        app = amb.ctx();
    }

    private Evento eventoDoAutor(String nome) {
        return app.eventos().listarMeus(nome, null, null, null).valor().get(0);
    }

    @Nested
    @DisplayName("RF 3.1 Autenticação e contas")
    class Autenticacao {

        @ParameterizedTest(name = "[{index}] login=''{0}'' senha=''{1}'' -> {2}")
        @CsvSource(quoteCharacter = '"', emptyValue = "", value = {
            "admin, Admin@123, true",
            "ADMIN, Admin@123, true",
            "admin, admin@123, false",
            "admin, \"\", false",
            "\"\", Admin@123, false",
            "naoexiste, Admin@123, false",
            "\"' OR '1'='1\", \"' OR '1'='1\", false",
            "inativo, Visual@123, false"
        })
        @DisplayName("RF3.1-1 acesso por login e senha (válidos, inválidos, vazios, injeção, inativo)")
        void login(String login, String senha, boolean esperado) {
            assertThat(app.autenticacao().entrar(login, senha.toCharArray()).sucesso()).isEqualTo(esperado);
        }

        @Test
        @DisplayName("RF3.1-6 um login não pode ser cadastrado duas vezes (inclusive variando maiúsculas)")
        void loginDuplicado() {
            amb.entrar(AmbienteTeste.ADMIN);
            Resultado<Usuario> r = app.usuarios().salvar(null, "Outro", "AUTOR", Perfil.AUTOR,
                    "Senha1234".toCharArray(), "Senha1234".toCharArray());
            assertThat(r.falhou()).isTrue();
            assertThat(r.mensagem().orElseThrow()).contains("já está em uso");
        }

        @ParameterizedTest(name = "[{index}] senha ''{0}'' válida? {1}")
        @CsvSource({"abc1234, false", "abcd1234, true", "abcdefgh, false", "12345678, false"})
        @DisplayName("RF3.1-4 limites da política de senha no cadastro")
        void limitesSenha(String senha, boolean valida) {
            amb.entrar(AmbienteTeste.ADMIN);
            assertThat(app.usuarios().salvar(null, "Novo", "novo" + senha.length() + valida, Perfil.VISUALIZADOR,
                    senha.toCharArray(), senha.toCharArray()).sucesso()).isEqualTo(valida);
        }

        @Test
        @DisplayName("RF3.1-3 usuário atualiza a própria senha; a antiga deixa de funcionar")
        void propriaSenha() {
            amb.entrar(AmbienteTeste.AUTOR);
            assertThat(app.conta().alterarSenha("Autor@123".toCharArray(), "Trocada99".toCharArray(),
                    "Trocada99".toCharArray()).sucesso()).isTrue();
            app.autenticacao().sair();
            assertThat(app.autenticacao().entrar("autor", "Autor@123".toCharArray()).falhou()).isTrue();
            assertThat(app.autenticacao().entrar("autor", "Trocada99".toCharArray()).sucesso()).isTrue();
        }

        @Test
        @DisplayName("RF2.1 administrador desativa conta e o usuário não consegue mais entrar")
        void desativarConta() {
            amb.entrar(AmbienteTeste.ADMIN);
            Usuario v2 = app.usuarios().listar(null, "visualizador2", null).valor().get(0);
            assertThat(app.usuarios().definirAtivo(v2.id(), false).sucesso()).isTrue();
            app.autenticacao().sair();
            assertThat(app.autenticacao().entrar("visualizador2", "Visual@123".toCharArray()).mensagem())
                    .hasValueSatisfying(m -> assertThat(m).contains("desativada"));
        }

        @Test
        @DisplayName("RF2.1 administrador redefine senha de outro usuário")
        void redefinirSenha() {
            amb.entrar(AmbienteTeste.ADMIN);
            Usuario v = app.usuarios().listar(null, "visualizador2", null).valor().get(0);
            assertThat(app.usuarios().redefinirSenha(v.id(), "Redef1234".toCharArray(), "Redef1234".toCharArray())
                    .sucesso()).isTrue();
            app.autenticacao().sair();
            assertThat(app.autenticacao().entrar("visualizador2", "Redef1234".toCharArray()).sucesso()).isTrue();
        }
    }

    @Nested
    @DisplayName("RF 2.4 Matriz de permissões (verificada na lógica, não só na interface)")
    class MatrizPermissoes {

        @ParameterizedTest(name = "[{index}] {0} gerencia usuários? {1}")
        @CsvSource({"admin, true", "autor, false", "visualizador, false"})
        void gerenciarUsuarios(String login, boolean permitido) {
            amb.entrar(login);
            assertThat(app.usuarios().listar(null, null, null).sucesso()).isEqualTo(permitido);
            assertThat(app.usuarios().salvar(null, "X", "x" + login, Perfil.AUTOR, "Senha1234".toCharArray(),
                    "Senha1234".toCharArray()).sucesso()).isEqualTo(permitido);
        }

        @ParameterizedTest(name = "[{index}] {0} cria eventos? {1}")
        @CsvSource({"admin, false", "autor, true", "visualizador, false"})
        void criarEventos(String login, boolean permitido) {
            amb.entrar(login);
            assertThat(app.eventos().salvar(null, "Novo", "01/01/2027", "Local", null).sucesso()).isEqualTo(permitido);
        }

        @ParameterizedTest(name = "[{index}] {0} consulta eventos recebidos? {1}")
        @CsvSource({"admin, false", "autor, false", "visualizador, true"})
        void consultarRecebidos(String login, boolean permitido) {
            amb.entrar(login);
            assertThat(app.eventos().listarCompartilhados(null, null, null, null, null).sucesso()).isEqualTo(permitido);
        }

        @ParameterizedTest(name = "[{index}] {0} consulta eventos próprios? {1}")
        @CsvSource({"admin, false", "autor, true", "visualizador, false"})
        void consultarProprios(String login, boolean permitido) {
            amb.entrar(login);
            assertThat(app.eventos().listarMeus(null, null, null, null).sucesso()).isEqualTo(permitido);
        }

        @Test
        @DisplayName("autor não edita, exclui, compartilha nem gerencia mídias de evento de outro autor")
        void eventosDeTerceiros() {
            amb.entrar(AmbienteTeste.AUTOR2);
            Evento corrida = eventoDoAutor("Corrida");
            amb.entrar(AmbienteTeste.AUTOR);
            long id = corrida.id();
            assertThat(app.eventos().salvar(id, "Hack", "01/01/2026", "X", null).falhou()).isTrue();
            assertThat(app.eventos().excluir(id).falhou()).isTrue();
            assertThat(app.compartilhamentos().compartilhar(id, 1).falhou()).isTrue();
            assertThat(app.compartilhamentos().autorizados(id).falhou()).isTrue();
            assertThat(app.midias().listar(id).falhou()).isTrue();
            amb.entrar(AmbienteTeste.AUTOR2);
            assertThat(eventoDoAutor("Corrida").nome()).startsWith("Corrida");
        }

        @Test
        @DisplayName("administrador não obtém automaticamente o conteúdo privado dos eventos")
        void adminSemConteudo() {
            amb.entrar(AmbienteTeste.AUTOR);
            Evento viagem = eventoDoAutor("Viagem");
            amb.entrar(AmbienteTeste.ADMIN);
            assertThat(app.eventos().detalhar(viagem.id()).falhou()).isTrue();
            assertThat(app.midias().listar(viagem.id()).falhou()).isTrue();
        }
    }

    @Nested
    @DisplayName("RF 3.2 Cadastro de eventos")
    class CadastroEventos {

        @BeforeEach
        void autor() {
            amb.entrar(AmbienteTeste.AUTOR);
        }

        @ParameterizedTest(name = "[{index}] nome=''{0}'' data=''{1}'' local=''{2}'' -> {3}")
        @CsvSource(value = {
            "Festa, 15/08/2026, Clube, true",
            "'', 15/08/2026, Clube, false",
            "'   ', 15/08/2026, Clube, false",
            "Festa, '', Clube, false",
            "Festa, 31/02/2026, Clube, false",
            "Festa, 29/02/2028, Clube, true",
            "Festa, 01/01/1900, Clube, true",
            "Festa, 31/12/1899, Clube, false",
            "Festa, 15/08/2026, '', false"
        }, emptyValue = "")
        @DisplayName("campos obrigatórios, datas válidas e limites")
        void validacoes(String nome, String data, String local, boolean ok) {
            assertThat(app.eventos().salvar(null, nome, data, local, null).sucesso()).isEqualTo(ok);
        }

        @Test
        @DisplayName("limite de tamanho do nome (120 caracteres)")
        void limiteNome() {
            assertThat(app.eventos().salvar(null, "n".repeat(120), "01/01/2026", "L", null).sucesso()).isTrue();
            assertThat(app.eventos().salvar(null, "n".repeat(121), "01/01/2026", "L", null).sucesso()).isFalse();
        }

        @Test
        @DisplayName("autor é obtido do usuário autenticado e o CRUD persiste")
        void crudPersiste() {
            Evento e = app.eventos().salvar(null, "Churrasco", "05/05/2026", "Sítio", "Com amigos").valor();
            assertThat(e.autorNome()).isEqualTo("Ana Autora");
            assertThat(app.eventos().salvar(e.id(), "Churrasco 2", "06/05/2026", "Sítio", null).sucesso()).isTrue();
            AmbienteTeste reaberto = amb.reabrir();
            reaberto.entrar(AmbienteTeste.AUTOR);
            assertThat(reaberto.ctx().eventos().listarMeus("Churrasco 2", null, null, null).valor()).hasSize(1);
            assertThat(reaberto.ctx().eventos().excluir(e.id()).sucesso()).isTrue();
            assertThat(reaberto.ctx().eventos().listarMeus("Churrasco", null, null, null).valor()).isEmpty();
        }

        @Test
        @DisplayName("filtros por nome, período e local; período invertido é rejeitado")
        void filtros() {
            assertThat(app.eventos().listarMeus("viagem", null, null, null).valor()).hasSize(1);
            assertThat(app.eventos().listarMeus(null, "01/12/2026", "31/12/2026", null).valor())
                    .extracting(Evento::nome).containsExactly("Formatura do curso");
            assertThat(app.eventos().listarMeus(null, null, null, "sala").valor()).hasSize(1);
            assertThat(app.eventos().listarMeus(null, "31/12/2026", "01/01/2026", null).falhou()).isTrue();
        }
    }

    @Nested
    @DisplayName("RF 3.3 Imagens e vídeos")
    class Midias {

        @Test
        @DisplayName("aceita imagens e vídeos válidos; rejeita formato não suportado e arquivo disfarçado")
        void formatos() throws Exception {
            amb.entrar(AmbienteTeste.AUTOR);
            Evento e = eventoDoAutor("Reunião");
            Path png = Files.copy(Path.of("exemplos/midias/formatura.png"), dir.resolve("f.png"));
            Path jpg = Files.copy(Path.of("exemplos/midias/praia.jpg"), dir.resolve("p.jpg"));
            Path mp4 = Files.copy(Path.of("exemplos/midias/video-exemplo.mp4"), dir.resolve("v.mp4"));
            Path exe = Files.writeString(dir.resolve("programa.exe"), "MZ");
            Path falso = Files.writeString(dir.resolve("falso.jpg"), "não sou imagem");
            Resultado<?> r = app.midias().adicionar(e.id(), List.of(png, jpg, mp4, exe, falso));
            assertThat(r.sucesso()).isTrue();
            assertThat(r.mensagem().orElseThrow()).contains("3 mídia(s)").contains("programa.exe").contains("falso.jpg");
            assertThat(app.midias().listar(e.id()).valor()).hasSize(3);
        }
    }

    @Nested
    @DisplayName("RF 3.4 Compartilhamento")
    class Compartilhamento {

        @Test
        @DisplayName("evento não compartilhado é privado; um visualizador recebe eventos de autores diferentes")
        void privacidadeEMultiplosAutores() {
            amb.entrar(AmbienteTeste.VISUALIZADOR2);
            List<Evento> recebidos = app.eventos().listarCompartilhados(null, null, null, null, null).valor();
            assertThat(recebidos).extracting(Evento::autorNome).contains("Ana Autora", "Bruno Autor");
            assertThat(recebidos).extracting(Evento::nome).doesNotContain("Reunião de planejamento");
            assertThat(app.eventos().listarCompartilhados(null, null, null, null, "bruno").valor())
                    .extracting(Evento::autorNome).containsOnly("Bruno Autor");
        }

        @Test
        @DisplayName("não compartilha com autor/admin nem duas vezes; revogação retira o acesso")
        void regras() {
            amb.entrar(AmbienteTeste.ADMIN);
            long idAutor2 = app.usuarios().listar(null, "autor2", null).valor().get(0).id();
            long idVis2 = app.usuarios().listar(null, "visualizador2", null).valor().get(0).id();
            amb.entrar(AmbienteTeste.AUTOR);
            Evento reuniao = eventoDoAutor("Reunião");
            assertThat(app.compartilhamentos().compartilhar(reuniao.id(), idAutor2).falhou()).isTrue();
            assertThat(app.compartilhamentos().compartilhar(reuniao.id(), idVis2).sucesso()).isTrue();
            assertThat(app.compartilhamentos().compartilhar(reuniao.id(), idVis2).falhou()).isTrue();
            amb.entrar(AmbienteTeste.VISUALIZADOR2);
            assertThat(app.eventos().detalhar(reuniao.id()).sucesso()).isTrue();
            amb.entrar(AmbienteTeste.AUTOR);
            assertThat(app.compartilhamentos().revogar(reuniao.id(), idVis2).sucesso()).isTrue();
            amb.entrar(AmbienteTeste.VISUALIZADOR2);
            assertThat(app.eventos().detalhar(reuniao.id()).falhou()).isTrue();
        }
    }

    @Nested
    @DisplayName("RF 2.1 Gerenciamento de usuários")
    class Usuarios {

        @Test
        @DisplayName("CRUD completo e filtros por nome, login e perfil")
        void crud() {
            amb.entrar(AmbienteTeste.ADMIN);
            Usuario novo = app.usuarios().salvar(null, "Fulano Teste", "fulano", Perfil.VISUALIZADOR,
                    "Fulano123".toCharArray(), "Fulano123".toCharArray()).valor();
            assertThat(app.usuarios().listar("fulano", null, null).valor()).containsExactly(novo);
            assertThat(app.usuarios().listar(null, "ful", Perfil.VISUALIZADOR).valor()).hasSize(1);
            assertThat(app.usuarios().listar(null, null, Perfil.ADMINISTRADOR).valor()).hasSize(1);
            assertThat(app.usuarios().salvar(novo.id(), "Fulano Alterado", "fulano", Perfil.AUTOR, null, null)
                    .valor().perfil()).isEqualTo(Perfil.AUTOR);
            assertThat(app.usuarios().buscar(novo.id()).valor().nome()).isEqualTo("Fulano Alterado");
            assertThat(app.usuarios().excluir(novo.id()).sucesso()).isTrue();
            assertThat(app.usuarios().buscar(novo.id()).falhou()).isTrue();
        }

        @Test
        @DisplayName("autor com eventos não é excluído (deve ser desativado)")
        void autorComEventos() {
            amb.entrar(AmbienteTeste.ADMIN);
            Usuario autor = app.usuarios().listar(null, "autor", Perfil.AUTOR).valor().get(0);
            assertThat(app.usuarios().excluir(autor.id()).mensagem().orElseThrow()).contains("Desative");
        }
    }
}
