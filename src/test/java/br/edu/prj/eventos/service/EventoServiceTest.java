package br.edu.prj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.EventoDados;
import br.edu.prj.eventos.domain.FiltroEvento;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;
import br.edu.prj.eventos.repository.EventoRepository;
import br.edu.prj.eventos.service.exception.AcessoNegadoException;
import br.edu.prj.eventos.service.exception.NaoEncontradoException;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.security.Sessao;
import br.edu.prj.eventos.support.Fixtures;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    @Mock
    private EventoRepository eventos;
    @Mock
    private CompartilhamentoRepository compartilhamentos;
    private final Sessao sessao = new Sessao();
    private EventoService service;
    private final EventoDados dados = new EventoDados("Festa", LocalDate.of(2026, 3, 10), "Clube", "  ");

    @BeforeEach
    void setUp() {
        service = new EventoService(eventos, new ControleAcesso(eventos, compartilhamentos, sessao), sessao);
    }

    @Test
    void autorCriaEventoComoProprioAutorEDescricaoVaziaViraNula() {
        sessao.iniciar(Fixtures.usuario(7, Perfil.AUTOR));
        when(eventos.salvar(any())).thenAnswer(i -> ((Evento) i.getArgument(0)).comId(1L));
        Evento e = service.criar(dados);
        assertThat(e.autorId()).isEqualTo(7L);
        assertThat(e.descricao()).isNull();
    }

    @Test
    void visualizadorEAdministradorNaoCriamEventos() {
        sessao.iniciar(Fixtures.usuario(2, Perfil.VISUALIZADOR));
        assertThatThrownBy(() -> service.criar(dados)).isInstanceOf(AcessoNegadoException.class);
        sessao.iniciar(Fixtures.usuario(1, Perfil.ADMINISTRADOR));
        assertThatThrownBy(() -> service.criar(dados)).isInstanceOf(AcessoNegadoException.class);
        assertThatThrownBy(() -> service.listarMeusEventos(null)).isInstanceOf(AcessoNegadoException.class);
        verify(eventos, never()).salvar(any());
    }

    @Test
    void autorNaoAlteraNemExcluiEventoDeOutroAutor() {
        sessao.iniciar(Fixtures.usuario(7, Perfil.AUTOR));
        when(eventos.buscarPorId(50)).thenReturn(Optional.of(Fixtures.evento(50, 8)));
        assertThatThrownBy(() -> service.atualizar(50, dados)).isInstanceOf(AcessoNegadoException.class);
        assertThatThrownBy(() -> service.excluir(50)).isInstanceOf(AcessoNegadoException.class);
        verify(eventos, never()).excluir(50);
    }

    @Test
    void autorAtualizaEExcluiProprioEvento() {
        sessao.iniciar(Fixtures.usuario(7, Perfil.AUTOR));
        when(eventos.buscarPorId(5)).thenReturn(Optional.of(Fixtures.evento(5, 7)));
        when(eventos.salvar(any())).thenAnswer(i -> i.getArgument(0));
        assertThat(service.atualizar(5, dados).nome()).isEqualTo("Festa");
        service.excluir(5);
        verify(eventos).excluir(5);
    }

    @Test
    void validacoesDeCampos() {
        sessao.iniciar(Fixtures.usuario(7, Perfil.AUTOR));
        assertThatThrownBy(() -> service.criar(new EventoDados(" ", LocalDate.now(), "L", null)))
                .hasMessageContaining("Nome");
        assertThatThrownBy(() -> service.criar(new EventoDados("N", null, "L", null)))
                .hasMessageContaining("Data");
        assertThatThrownBy(() -> service.criar(new EventoDados("N", LocalDate.now(), "", null)))
                .hasMessageContaining("Local");
        assertThatThrownBy(() -> service.criar(null)).isInstanceOf(ValidacaoException.class);
    }

    @Test
    void visualizadorListaSomenteCompartilhadosEFiltroDeDataInvertidoErra() {
        sessao.iniciar(Fixtures.usuario(9, Perfil.VISUALIZADOR));
        FiltroEvento f = new FiltroEvento("x", null, null, null, "ana");
        when(eventos.listarCompartilhadosCom(9, f)).thenReturn(List.of(Fixtures.evento(1, 2)));
        assertThat(service.listarCompartilhadosComigo(f)).hasSize(1);
        FiltroEvento invertido = new FiltroEvento(null, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), null, null);
        assertThatThrownBy(() -> service.listarCompartilhadosComigo(invertido)).isInstanceOf(ValidacaoException.class);
    }

    @Test
    void detalharExigeCompartilhamentoParaVisualizador() {
        sessao.iniciar(Fixtures.usuario(9, Perfil.VISUALIZADOR));
        when(eventos.buscarPorId(1)).thenReturn(Optional.of(Fixtures.evento(1, 2)));
        when(compartilhamentos.existe(1, 9)).thenReturn(false);
        assertThatThrownBy(() -> service.detalhar(1)).isInstanceOf(NaoEncontradoException.class);
        when(compartilhamentos.existe(1, 9)).thenReturn(true);
        assertThat(service.detalhar(1).id()).isEqualTo(1L);
    }

    @Test
    void administradorNaoDetalhaEventos() {
        sessao.iniciar(Fixtures.usuario(1, Perfil.ADMINISTRADOR));
        assertThatThrownBy(() -> service.detalhar(1)).isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void autorNaoVeEventoDeOutroAutorEInexistente() {
        sessao.iniciar(Fixtures.usuario(7, Perfil.AUTOR));
        when(eventos.buscarPorId(1)).thenReturn(Optional.of(Fixtures.evento(1, 2)));
        when(eventos.buscarPorId(2)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.detalhar(1)).isInstanceOf(NaoEncontradoException.class);
        assertThatThrownBy(() -> service.detalhar(2)).isInstanceOf(NaoEncontradoException.class);
    }
}
