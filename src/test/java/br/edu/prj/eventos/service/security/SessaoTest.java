package br.edu.prj.eventos.service.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.service.exception.AcessoNegadoException;
import br.edu.prj.eventos.service.exception.AutenticacaoException;
import br.edu.prj.eventos.support.Fixtures;

import org.junit.jupiter.api.Test;

class SessaoTest {

    private final Sessao sessao = new Sessao();

    @Test
    void semLoginExigeAutenticacao() {
        assertThat(sessao.autenticado()).isFalse();
        assertThatThrownBy(sessao::exigirUsuario).isInstanceOf(AutenticacaoException.class);
        assertThatThrownBy(() -> sessao.exigirPerfil(Perfil.AUTOR)).isInstanceOf(AutenticacaoException.class);
    }

    @Test
    void verificaPerfil() {
        sessao.iniciar(Fixtures.usuario(1, Perfil.VISUALIZADOR));
        assertThat(sessao.exigirPerfil(Perfil.AUTOR, Perfil.VISUALIZADOR).id()).isEqualTo(1L);
        assertThatThrownBy(() -> sessao.exigirPerfil(Perfil.ADMINISTRADOR))
                .isInstanceOf(AcessoNegadoException.class).hasMessageContaining("Visualizador");
    }

    @Test
    void atualizarSoAfetaMesmoUsuarioEEncerrarLimpa() {
        sessao.iniciar(Fixtures.usuario(1, Perfil.AUTOR));
        sessao.atualizar(Fixtures.usuario(2, Perfil.AUTOR));
        assertThat(sessao.exigirUsuario().id()).isEqualTo(1L);
        sessao.atualizar(Fixtures.usuario(1, Perfil.AUTOR).comDados("Novo", "user1", Perfil.AUTOR));
        assertThat(sessao.exigirUsuario().nome()).isEqualTo("Novo");
        sessao.encerrar();
        assertThat(sessao.usuarioAtual()).isEmpty();
    }
}
