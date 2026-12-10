package br.edu.prj.eventos.support;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.prj.eventos.config.AppConfig;
import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.config.DadosIniciais;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.service.security.PasswordHasher;

import java.nio.file.Path;

/**
 * Instância completa da aplicação (todas as camadas reais + SQLite) em um diretório temporário,
 * isolada da base de produção do usuário. Usa poucas iterações de hash para acelerar os testes.
 */
public final class AmbienteTeste {

    public static final String ADMIN = "admin";
    public static final String AUTOR = "autor";
    public static final String AUTOR2 = "autor2";
    public static final String VISUALIZADOR = "visualizador";
    public static final String VISUALIZADOR2 = "visualizador2";

    private final Path diretorio;
    private final AppContext ctx;

    private AmbienteTeste(Path diretorio, boolean demo) {
        this.diretorio = diretorio;
        this.ctx = new AppContext(new AppConfig(diretorio, demo), new PasswordHasher(1_000));
        ctx.inicializar();
    }

    /** Banco com os dados de demonstração (3 perfis, eventos, mídias e compartilhamentos). */
    public static AmbienteTeste comDemo(Path dir) {
        return new AmbienteTeste(dir, true);
    }

    /** Banco apenas com o administrador inicial. */
    public static AmbienteTeste vazio(Path dir) {
        return new AmbienteTeste(dir, false);
    }

    /** Reabre a aplicação sobre o mesmo diretório (simula fechar e abrir o sistema). */
    public AmbienteTeste reabrir() {
        return new AmbienteTeste(diretorio, true);
    }

    public AppContext ctx() {
        return ctx;
    }

    public Path diretorio() {
        return diretorio;
    }

    public Usuario entrar(String login) {
        ctx.autenticacao().sair();
        Resultado<Usuario> r = ctx.autenticacao().entrar(login, senhaDemo(login).toCharArray());
        assertThat(r.sucesso()).as("login de %s: %s", login, r).isTrue();
        return r.valor();
    }

    public static String senhaDemo(String login) {
        if (ADMIN.equals(login)) {
            return DadosIniciais.SENHA_ADMIN_DEMO;
        }
        return login.startsWith("autor") ? DadosIniciais.SENHA_AUTOR_DEMO : DadosIniciais.SENHA_VISUALIZADOR_DEMO;
    }
}
