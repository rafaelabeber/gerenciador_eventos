package br.edu.prj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.edu.prj.eventos.domain.Compartilhamento;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;
import br.edu.prj.eventos.repository.EventoRepository;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.exception.AcessoNegadoException;
import br.edu.prj.eventos.service.exception.ConflitoException;
import br.edu.prj.eventos.service.exception.NaoEncontradoException;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.security.Sessao;
import br.edu.prj.eventos.support.Fixtures;
import br.edu.prj.eventos.support.TxDireto;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CompartilhamentoServiceTest {

    @Mock
    private CompartilhamentoRepository compartilhamentos;
    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private EventoRepository eventos;
    private final Sessao sessao = new Sessao();
    private CompartilhamentoService service;

    @BeforeEach
    void setUp() {
        service = new CompartilhamentoService(compartilhamentos, usuarios,
                new ControleAcesso(eventos, compartilhamentos, sessao), sessao, new TxDireto());
        sessao.iniciar(Fixtures.usuario(7, Perfil.AUTOR));
        when(eventos.buscarPorId(1)).thenReturn(Optional.of(Fixtures.evento(1, 7)));
    }

    @Test
    void compartilhaComVisualizadorAtivo() {
        when(usuarios.buscarPorId(9)).thenReturn(Optional.of(Fixtures.usuario(9, Perfil.VISUALIZADOR)));
        Compartilhamento c = new Compartilhamento(1L, 1L, 9L, "V", "v", null);
        when(compartilhamentos.inserir(1, 9)).thenReturn(c);
        assertThat(service.compartilhar(1, 9)).isEqualTo(c);
    }

    @Test
    void impedeCompartilhamentoDuplicado() {
        when(usuarios.buscarPorId(9)).thenReturn(Optional.of(Fixtures.usuario(9, Perfil.VISUALIZADOR)));
        when(compartilhamentos.existe(1, 9)).thenReturn(true);
        assertThatThrownBy(() -> service.compartilhar(1, 9)).isInstanceOf(ConflitoException.class);
        verify(compartilhamentos, never()).inserir(anyLong(), anyLong());
    }

    @Test
    void somenteParaPerfilVisualizadorAtivo() {
        when(usuarios.buscarPorId(8)).thenReturn(Optional.of(Fixtures.usuario(8, Perfil.AUTOR)));
        assertThatThrownBy(() -> service.compartilhar(1, 8)).isInstanceOf(ValidacaoException.class);
        when(usuarios.buscarPorId(9)).thenReturn(Optional.of(Fixtures.usuario(9, Perfil.VISUALIZADOR).comAtivo(false)));
        assertThatThrownBy(() -> service.compartilhar(1, 9)).hasMessageContaining("desativada");
        when(usuarios.buscarPorId(10)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.compartilhar(1, 10)).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    void outroAutorNaoCompartilhaNemRevoga() {
        sessao.iniciar(Fixtures.usuario(8, Perfil.AUTOR));
        assertThatThrownBy(() -> service.compartilhar(1, 9)).isInstanceOf(AcessoNegadoException.class);
        assertThatThrownBy(() -> service.revogar(1, 9)).isInstanceOf(AcessoNegadoException.class);
        assertThatThrownBy(() -> service.listarAutorizados(1)).isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void revogarInexistenteInforma() {
        when(compartilhamentos.remover(1, 9)).thenReturn(false);
        assertThatThrownBy(() -> service.revogar(1, 9)).isInstanceOf(NaoEncontradoException.class);
        when(compartilhamentos.remover(1, 9)).thenReturn(true);
        service.revogar(1, 9);
    }

    @Test
    void listaVisualizadoresEAutorizados() {
        when(usuarios.listarAtivosPorPerfil(Perfil.VISUALIZADOR)).thenReturn(List.of(Fixtures.usuario(9, Perfil.VISUALIZADOR)));
        assertThat(service.listarVisualizadoresDisponiveis()).hasSize(1);
        when(compartilhamentos.listarPorEvento(1)).thenReturn(List.of());
        assertThat(service.listarAutorizados(1)).isEmpty();
    }
}
