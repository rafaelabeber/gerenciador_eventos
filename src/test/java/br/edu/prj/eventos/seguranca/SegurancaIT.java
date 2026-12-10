package br.edu.prj.eventos.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.Midia;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.support.AmbienteTeste;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Testes da auditoria de segurança (seção 7.6), executados somente sobre a própria aplicação em
 * base temporária. Resultados consolidados em docs/AUDITORIA_SEGURANCA.md.
 */
@DisplayName("Auditoria de segurança")
class SegurancaIT {

    @TempDir
    Path dir;
    AmbienteTeste amb;
    AppContext app;

    @BeforeEach
    void iniciar() {
        amb = AmbienteTeste.comDemo(dir);
        app = amb.ctx();
    }

    @Test
    @DisplayName("SEG-01 senhas armazenadas apenas como hash PBKDF2 com salt único")
    void senhasComHash() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + dir.resolve("eventos.db"));
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT login, senha_hash FROM usuario")) {
            java.util.Set<String> salts = new java.util.HashSet<>();
            while (rs.next()) {
                String hash = rs.getString(2);
                assertThat(hash).startsWith("pbkdf2-sha256$").doesNotContain("@123");
                salts.add(hash.split("\\$")[2]);
            }
            assertThat(salts).hasSizeGreaterThan(5);
        }
    }

    @Test
    @DisplayName("SEG-02 injeção de SQL em login e filtros não altera nem expõe dados")
    void injecaoSql() {
        assertThat(app.autenticacao().entrar("admin'--", "x".toCharArray()).falhou()).isTrue();
        assertThat(app.autenticacao().entrar("' OR 1=1 --", "' OR 1=1 --".toCharArray()).falhou()).isTrue();
        amb.entrar(AmbienteTeste.ADMIN);
        assertThat(app.usuarios().listar("' OR '1'='1", null, null).valor()).isEmpty();
        assertThat(app.usuarios().listar("x'; DROP TABLE usuario; --", null, null).valor()).isEmpty();
        amb.entrar(AmbienteTeste.VISUALIZADOR);
        assertThat(app.eventos().listarCompartilhados("%' OR 1=1 --", null, null, null, "' OR ''='").valor()).isEmpty();
        amb.entrar(AmbienteTeste.ADMIN);
        assertThat(app.usuarios().listar(null, null, null).valor()).hasSizeGreaterThan(5);
    }

    @Test
    @DisplayName("SEG-03 sem sessão nenhuma operação é executada")
    void semSessao() {
        app.autenticacao().sair();
        assertThat(app.usuarios().listar(null, null, null).mensagem().orElseThrow()).contains("login");
        assertThat(app.eventos().listarMeus(null, null, null, null).falhou()).isTrue();
        assertThat(app.eventos().detalhar(1).falhou()).isTrue();
        assertThat(app.midias().conteudo(1).falhou()).isTrue();
        assertThat(app.compartilhamentos().compartilhar(1, 1).falhou()).isTrue();
    }

    @Test
    @DisplayName("SEG-04 acesso direto por id a evento e mídias sem autorização e após revogação")
    void acessoDiretoPorId() {
        amb.entrar(AmbienteTeste.AUTOR);
        Evento viagem = app.eventos().listarMeus("Viagem", null, null, null).valor().get(0);
        List<Midia> midias = app.midias().listar(viagem.id()).valor();
        amb.entrar(AmbienteTeste.VISUALIZADOR2); // nunca teve acesso
        for (Midia m : midias) {
            assertThat(app.midias().conteudo(m.id()).falhou()).isTrue();
            assertThat(app.midias().miniatura(m.id()).falhou()).isTrue();
            assertThat(app.midias().prepararReproducao(m.id()).falhou()).isTrue();
            assertThat(app.midias().remover(m.id()).falhou()).isTrue();
        }
        amb.entrar(AmbienteTeste.VISUALIZADOR); // tem acesso
        assertThat(app.midias().conteudo(midias.get(0).id()).sucesso()).isTrue();
        assertThat(app.midias().remover(midias.get(0).id()).falhou()).as("visualizador não remove mídia").isTrue();
        amb.entrar(AmbienteTeste.AUTOR);
        Usuario carla = app.compartilhamentos().autorizados(viagem.id()).valor().stream()
                .map(c -> new Usuario(c.visualizadorId(), c.visualizadorNome(), c.visualizadorLogin(), "-",
                        Perfil.VISUALIZADOR, true, null)).findFirst().orElseThrow();
        app.compartilhamentos().revogar(viagem.id(), carla.id());
        amb.entrar(AmbienteTeste.VISUALIZADOR);
        assertThat(app.midias().conteudo(midias.get(0).id()).falhou()).isTrue();
        assertThat(app.eventos().detalhar(viagem.id()).falhou()).isTrue();
    }

    @Test
    @DisplayName("SEG-05 mensagem de erro não revela se o evento existe (inexistente x sem permissão)")
    void naoEnumeraEventos() {
        amb.entrar(AmbienteTeste.AUTOR);
        long privado = app.eventos().listarMeus("Reunião", null, null, null).valor().get(0).id();
        amb.entrar(AmbienteTeste.VISUALIZADOR);
        String semPermissao = app.eventos().detalhar(privado).mensagem().orElseThrow();
        String inexistente = app.eventos().detalhar(999_999).mensagem().orElseThrow();
        assertThat(semPermissao).isEqualTo(inexistente);
    }

    @Test
    @DisplayName("SEG-06 força bruta: login bloqueado após 5 tentativas inválidas")
    void forcaBruta() {
        for (int i = 0; i < 5; i++) {
            assertThat(app.autenticacao().entrar("admin", "errada".toCharArray()).falhou()).isTrue();
        }
        assertThat(app.autenticacao().entrar("admin", "Admin@123".toCharArray()).mensagem().orElseThrow())
                .contains("Muitas tentativas");
    }

    @Test
    @DisplayName("SEG-07 nome de arquivo com travessia de diretório é neutralizado; temporário fica na área da aplicação")
    void caminhosDeArquivo() throws Exception {
        amb.entrar(AmbienteTeste.AUTOR);
        Evento e = app.eventos().salvar(null, "Seg", "01/01/2026", "L", null).valor();
        Path sub = Files.createDirectories(dir.resolve("a/b"));
        Path img = Files.copy(Path.of("exemplos/midias/formatura.png"), sub.resolve("..%2F..%2Fx.png"));
        Midia m = app.midias().adicionar(e.id(), List.of(img)).valor().get(0);
        assertThat(m.nomeArquivo()).doesNotContain("/").doesNotContain("\\");
        Path temp = app.midias().prepararReproducao(m.id()).valor();
        assertThat(temp.toAbsolutePath().normalize()).startsWith(dir.resolve("tmp").toAbsolutePath());
        assertThat(temp.getFileName().toString()).startsWith("midia-" + m.id() + "-").endsWith(".png");
    }

    @Test
    @DisplayName("SEG-08 usuário não altera o próprio perfil nem desativa a si mesmo")
    void elevacaoDePrivilegio() {
        amb.entrar(AmbienteTeste.ADMIN);
        Usuario admin = app.autenticacao().usuarioLogado().orElseThrow();
        assertThat(app.usuarios().salvar(admin.id(), admin.nome(), admin.login(), Perfil.AUTOR, null, null).falhou())
                .isTrue();
        assertThat(app.usuarios().definirAtivo(admin.id(), false).falhou()).isTrue();
        amb.entrar(AmbienteTeste.VISUALIZADOR);
        assertThat(app.usuarios().salvar(3L, "x", "x", Perfil.ADMINISTRADOR, null, null).falhou()).isTrue();
    }
}
