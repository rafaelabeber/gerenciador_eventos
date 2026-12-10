package br.edu.prj.eventos.integracao;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.domain.Compartilhamento;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.Midia;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.TipoMidia;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.support.AmbienteTeste;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Integração Controllers → Services → Repositories → SQLite, cobrindo o roteiro de verificação. */
class FluxoServicosIT {

    @TempDir
    Path dir;

    @Test
    @DisplayName("roteiro 11.2: autor cria, compartilha; só o visualizador autorizado vê; revogação remove acesso")
    void roteiroCompleto() throws Exception {
        AmbienteTeste amb = AmbienteTeste.comDemo(dir);
        AppContext ctx = amb.ctx();

        amb.entrar(AmbienteTeste.ADMIN);
        List<Usuario> todos = ctx.usuarios().listar(null, null, null).valor();
        assertThat(todos).extracting(Usuario::perfil)
                .contains(Perfil.ADMINISTRADOR, Perfil.AUTOR, Perfil.VISUALIZADOR);

        amb.entrar(AmbienteTeste.AUTOR);
        Evento evento = ctx.eventos().salvar(null, "Aniversário", "10/10/2026", "Salão", "Festa").valor();
        Path img = dir.resolve("foto.png");
        Files.write(img, br.edu.prj.eventos.support.Fixtures.png(300, 200));
        Path video = dir.resolve("clip.mp4");
        Files.copy(Path.of("exemplos/midias/video-exemplo.mp4"), video);
        assertThat(ctx.midias().adicionar(evento.id(), List.of(img, video)).valor()).hasSize(2);

        Usuario carla = ctx.compartilhamentos().disponiveis(evento.id()).valor().stream()
                .filter(u -> u.login().equals(AmbienteTeste.VISUALIZADOR)).findFirst().orElseThrow();
        assertThat(ctx.compartilhamentos().compartilhar(evento.id(), carla.id()).sucesso()).isTrue();
        assertThat(ctx.compartilhamentos().compartilhar(evento.id(), carla.id()).mensagem().orElseThrow())
                .contains("já está compartilhado");
        assertThat(ctx.compartilhamentos().disponiveis(evento.id()).valor()).extracting(Usuario::id)
                .doesNotContain(carla.id());

        amb.entrar(AmbienteTeste.VISUALIZADOR);
        assertThat(ctx.eventos().listarCompartilhados(null, null, null, null, null).valor())
                .extracting(Evento::nome).contains("Aniversário");
        List<Midia> midias = ctx.midias().listar(evento.id()).valor();
        assertThat(midias).extracting(Midia::tipo).containsExactlyInAnyOrder(TipoMidia.IMAGEM, TipoMidia.VIDEO);
        Midia v = midias.stream().filter(m -> m.tipo() == TipoMidia.VIDEO).findFirst().orElseThrow();
        Path temp = ctx.midias().prepararReproducao(v.id()).valor();
        assertThat(temp).startsWith(amb.diretorio().resolve("tmp")).exists();
        assertThat(Files.readAllBytes(temp)).isEqualTo(Files.readAllBytes(video));

        amb.entrar(AmbienteTeste.VISUALIZADOR2);
        assertThat(ctx.eventos().listarCompartilhados(null, null, null, null, null).valor())
                .extracting(Evento::nome).doesNotContain("Aniversário");
        assertThat(ctx.eventos().detalhar(evento.id()).falhou()).isTrue();
        assertThat(ctx.midias().listar(evento.id()).falhou()).isTrue();

        amb.entrar(AmbienteTeste.AUTOR);
        assertThat(ctx.compartilhamentos().autorizados(evento.id()).valor())
                .extracting(Compartilhamento::visualizadorLogin).containsExactly(AmbienteTeste.VISUALIZADOR);
        assertThat(ctx.compartilhamentos().revogar(evento.id(), carla.id()).sucesso()).isTrue();

        amb.entrar(AmbienteTeste.VISUALIZADOR);
        assertThat(ctx.eventos().listarCompartilhados(null, null, null, null, null).valor())
                .extracting(Evento::nome).doesNotContain("Aniversário");
        assertThat(ctx.midias().conteudo(midias.get(0).id()).falhou()).isTrue();

        // fecha e reabre: dados e mídias persistem
        AmbienteTeste reaberto = amb.reabrir();
        reaberto.entrar(AmbienteTeste.AUTOR);
        assertThat(reaberto.ctx().eventos().listarMeus("Aniversário", null, null, null).valor()).hasSize(1);
        assertThat(reaberto.ctx().midias().listar(evento.id()).valor()).hasSize(2);
    }

    @Test
    @DisplayName("mídia permanece acessível após o arquivo original ser apagado (conteúdo no banco)")
    void midiaIndependeDoArquivoOriginal() throws Exception {
        AmbienteTeste amb = AmbienteTeste.comDemo(dir);
        amb.entrar(AmbienteTeste.AUTOR);
        Evento e = amb.ctx().eventos().salvar(null, "E", "01/01/2026", "L", null).valor();
        Path img = dir.resolve("original.png");
        byte[] bytes = br.edu.prj.eventos.support.Fixtures.png(50, 50);
        Files.write(img, bytes);
        Midia m = amb.ctx().midias().adicionar(e.id(), List.of(img)).valor().get(0);
        Files.delete(img);
        assertThat(amb.ctx().midias().conteudo(m.id()).valor()).isEqualTo(bytes);
        assertThat(amb.ctx().midias().miniatura(m.id()).valor()).isPresent();
        assertThat(amb.ctx().midias().remover(m.id()).sucesso()).isTrue();
        assertThat(amb.ctx().midias().listar(e.id()).valor()).isEmpty();
    }

    @Test
    @DisplayName("dados de demonstração: carregados uma única vez e banco sem demo tem só o admin")
    void dadosIniciais() {
        AmbienteTeste amb = AmbienteTeste.comDemo(dir.resolve("demo"));
        amb.entrar(AmbienteTeste.ADMIN);
        int qtd = amb.ctx().usuarios().listar(null, null, null).valor().size();
        AmbienteTeste reaberto = amb.reabrir();
        reaberto.entrar(AmbienteTeste.ADMIN);
        assertThat(reaberto.ctx().usuarios().listar(null, null, null).valor()).hasSize(qtd);

        AmbienteTeste vazio = AmbienteTeste.vazio(dir.resolve("vazio"));
        vazio.entrar(AmbienteTeste.ADMIN);
        assertThat(vazio.ctx().usuarios().listar(null, null, null).valor()).hasSize(1);
    }

    @Test
    @DisplayName("Minha conta: qualquer perfil altera o próprio nome e senha")
    void minhaConta() {
        AmbienteTeste amb = AmbienteTeste.comDemo(dir);
        amb.entrar(AmbienteTeste.VISUALIZADOR);
        assertThat(amb.ctx().conta().atualizarNome("Carla Renomeada").valor().nome()).isEqualTo("Carla Renomeada");
        assertThat(amb.ctx().conta().alterarSenha("Visual@123".toCharArray(), "NovaSenha9".toCharArray(),
                "NovaSenha9".toCharArray()).sucesso()).isTrue();
        amb.ctx().autenticacao().sair();
        assertThat(amb.ctx().autenticacao().entrar(AmbienteTeste.VISUALIZADOR, "Visual@123".toCharArray()).falhou())
                .isTrue();
        assertThat(amb.ctx().autenticacao().entrar(AmbienteTeste.VISUALIZADOR, "NovaSenha9".toCharArray()).sucesso())
                .isTrue();
    }
}
