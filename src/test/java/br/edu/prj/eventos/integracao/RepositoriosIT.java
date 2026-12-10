package br.edu.prj.eventos.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.EventoDados;
import br.edu.prj.eventos.domain.FiltroEvento;
import br.edu.prj.eventos.domain.FiltroUsuario;
import br.edu.prj.eventos.domain.Midia;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.TipoMidia;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.DataAccessException;
import br.edu.prj.eventos.repository.jdbc.Database;
import br.edu.prj.eventos.repository.jdbc.JdbcCompartilhamentoRepository;
import br.edu.prj.eventos.repository.jdbc.JdbcEventoRepository;
import br.edu.prj.eventos.repository.jdbc.JdbcMidiaRepository;
import br.edu.prj.eventos.repository.jdbc.JdbcUsuarioRepository;

import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Integração Repositories ↔ SQLite real (arquivo temporário isolado). */
class RepositoriosIT {

    @TempDir
    Path dir;
    private Database db;
    private JdbcUsuarioRepository usuarios;
    private JdbcEventoRepository eventos;
    private JdbcMidiaRepository midias;
    private JdbcCompartilhamentoRepository compartilhamentos;
    private Usuario autor;
    private Usuario vis;

    @BeforeEach
    void setUp() {
        db = new Database("jdbc:sqlite:" + dir.resolve("teste.db"));
        db.inicializarEsquema();
        db.inicializarEsquema(); // idempotente
        usuarios = new JdbcUsuarioRepository(db);
        eventos = new JdbcEventoRepository(db);
        midias = new JdbcMidiaRepository(db);
        compartilhamentos = new JdbcCompartilhamentoRepository(db);
        autor = usuarios.salvar(Usuario.novo("Ana Autora", "ana", "h", Perfil.AUTOR));
        vis = usuarios.salvar(Usuario.novo("Carla Vis", "carla", "h", Perfil.VISUALIZADOR));
    }

    private Evento evento(String nome, LocalDate data, String local) {
        return eventos.salvar(Evento.novo(new EventoDados(nome, data, local, null), autor.id()));
    }

    @Test
    void usuarioCrudEFiltros() {
        assertThat(autor.id()).isNotNull();
        assertThat(autor.criadoEm()).isNotNull();
        assertThat(usuarios.buscarPorLogin("ANA")).contains(autor);
        assertThat(usuarios.listar(new FiltroUsuario("autora", null, null))).containsExactly(autor);
        assertThat(usuarios.listar(new FiltroUsuario(null, "car", Perfil.VISUALIZADOR))).containsExactly(vis);
        assertThat(usuarios.listar(new FiltroUsuario(null, null, Perfil.ADMINISTRADOR))).isEmpty();
        assertThat(usuarios.listar(null)).hasSize(2);
        Usuario alterado = usuarios.salvar(vis.comDados("Carla Nova", "carla2", Perfil.VISUALIZADOR).comAtivo(false));
        assertThat(alterado.login()).isEqualTo("carla2");
        assertThat(usuarios.listarAtivosPorPerfil(Perfil.VISUALIZADOR)).isEmpty();
        assertThat(usuarios.contar()).isEqualTo(2);
        assertThat(usuarios.contarAdministradoresAtivos()).isZero();
        assertThat(usuarios.excluir(vis.id())).isTrue();
        assertThat(usuarios.buscarPorId(vis.id())).isEmpty();
    }

    @Test
    @DisplayName("login único sem diferenciar maiúsculas (restrição do banco)")
    void loginUnico() {
        assertThatThrownBy(() -> usuarios.salvar(Usuario.novo("Outra", "AnA", "h", Perfil.AUTOR)))
                .isInstanceOfSatisfying(DataAccessException.class, e -> assertThat(e.isViolacaoUnicidade()).isTrue());
    }

    @Test
    @DisplayName("curingas digitados no filtro são tratados literalmente")
    void curingasEscapados() {
        evento("100% diversão", LocalDate.of(2026, 1, 1), "A_B");
        evento("Outro", LocalDate.of(2026, 1, 2), "AxB");
        assertThat(eventos.listarPorAutor(autor.id(), new FiltroEvento("%", null, null, null, null))).hasSize(1);
        assertThat(eventos.listarPorAutor(autor.id(), new FiltroEvento(null, null, null, "A_B", null))).hasSize(1);
    }

    @Test
    void eventoCrudFiltrosEOrdenacao() {
        Evento e1 = evento("Festa junina", LocalDate.of(2026, 6, 20), "Escola");
        Evento e2 = evento("Viagem", LocalDate.of(2026, 1, 10), "Praia");
        assertThat(eventos.listarPorAutor(autor.id(), FiltroEvento.vazio())).containsExactly(e1, e2);
        FiltroEvento periodo = new FiltroEvento(null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, null);
        assertThat(eventos.listarPorAutor(autor.id(), periodo)).containsExactly(e2);
        assertThat(eventos.listarPorAutor(autor.id(), new FiltroEvento("JUNINA", null, null, "esc", null)))
                .containsExactly(e1);
        Evento alterado = eventos.salvar(e1.comDados(new EventoDados("Festa", e1.data(), "Clube", "desc")));
        assertThat(alterado.local()).isEqualTo("Clube");
        assertThat(alterado.autorNome()).isEqualTo("Ana Autora");
        assertThat(eventos.contarPorAutor(autor.id())).isEqualTo(2);
        assertThat(eventos.excluir(e2.id())).isTrue();
        assertThat(eventos.excluir(e2.id())).isFalse();
    }

    @Test
    @DisplayName("autor com eventos não pode ser removido (FK RESTRICT)")
    void chaveEstrangeiraRestrict() {
        evento("E", LocalDate.of(2026, 1, 1), "L");
        assertThatThrownBy(() -> usuarios.excluir(autor.id()))
                .isInstanceOfSatisfying(DataAccessException.class,
                        e -> assertThat(e.isViolacaoChaveEstrangeira()).isTrue());
    }

    @Test
    @DisplayName("conteúdo binário é gravado no SQLite e removido em cascata com o evento")
    void midiaBlobECascata() {
        Evento e = evento("E", LocalDate.of(2026, 1, 1), "L");
        byte[] conteudo = {1, 2, 3, 4, 5};
        Midia m = midias.inserir(new Midia(null, e.id(), TipoMidia.VIDEO, "v.mp4", "video/mp4", 5, null),
                conteudo, null);
        assertThat(m.tamanhoBytes()).isEqualTo(5);
        assertThat(midias.buscarConteudo(m.id())).hasValueSatisfying(b -> assertThat(b).containsExactly(conteudo));
        assertThat(midias.buscarMiniatura(m.id())).isEmpty();
        assertThat(midias.listarPorEvento(e.id())).containsExactly(m);
        compartilhamentos.inserir(e.id(), vis.id());
        eventos.excluir(e.id());
        assertThat(midias.buscarPorId(m.id())).isEmpty();
        assertThat(compartilhamentos.contarPorVisualizador(vis.id())).isZero();
        assertThat(midias.excluir(m.id())).isFalse();
    }

    @Test
    void compartilhamentoUnicoListagemERevogacao() {
        Evento e = evento("E", LocalDate.of(2026, 1, 1), "L");
        var c = compartilhamentos.inserir(e.id(), vis.id());
        assertThat(c.visualizadorLogin()).isEqualTo("carla");
        assertThatThrownBy(() -> compartilhamentos.inserir(e.id(), vis.id()))
                .isInstanceOfSatisfying(DataAccessException.class, x -> assertThat(x.isViolacaoUnicidade()).isTrue());
        assertThat(compartilhamentos.existe(e.id(), vis.id())).isTrue();
        assertThat(eventos.listarCompartilhadosCom(vis.id(), new FiltroEvento(null, null, null, null, "ana")))
                .extracting(Evento::id).containsExactly(e.id());
        assertThat(eventos.listarCompartilhadosCom(vis.id(), new FiltroEvento(null, null, null, null, "zé"))).isEmpty();
        assertThat(compartilhamentos.listarPorEvento(e.id())).hasSize(1);
        assertThat(compartilhamentos.remover(e.id(), vis.id())).isTrue();
        assertThat(eventos.listarCompartilhadosCom(vis.id(), null)).isEmpty();
        assertThat(compartilhamentos.remover(e.id(), vis.id())).isFalse();
    }

    @Test
    @DisplayName("transação desfaz todas as operações quando ocorre erro")
    void rollback() {
        assertThatThrownBy(() -> db.emTransacao(() -> {
            evento("Dentro da transação", LocalDate.of(2026, 1, 1), "L");
            throw new IllegalStateException("falha simulada");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(eventos.listarPorAutor(autor.id(), null)).isEmpty();
        Integer r = db.emTransacao(() -> db.emTransacao(() -> 42)); // aninhada
        assertThat(r).isEqualTo(42);
    }
}
