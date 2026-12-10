package br.edu.prj.eventos.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.EventoDados;
import br.edu.prj.eventos.domain.FormatoExportacao;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.repository.DataAccessException;
import br.edu.prj.eventos.service.EventoService;
import br.edu.prj.eventos.service.ExportacaoService;
import br.edu.prj.eventos.service.MidiaService;
import br.edu.prj.eventos.service.UsuarioService;
import br.edu.prj.eventos.service.exception.AcessoNegadoException;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.support.Fixtures;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Testa a conversão de entradas e de exceções em {@link Resultado} pelos controllers. */
class ControllersTest {

    @Test
    void eventoControllerConverteDataEDelegaCriacao() {
        EventoService service = mock(EventoService.class);
        Evento e = Fixtures.evento(1, 2);
        when(service.criar(new EventoDados("N", LocalDate.of(2026, 5, 1), "L", "D"))).thenReturn(e);
        Resultado<Evento> r = new EventoController(service).salvar(null, "N", "01/05/2026", "L", "D");
        assertThat(r.sucesso()).isTrue();
        assertThat(r.valor()).isEqualTo(e);
        assertThat(r.mensagem()).contains("Evento cadastrado com sucesso.");
    }

    @Test
    void eventoControllerDataInvalidaNaoChamaService() {
        EventoService service = mock(EventoService.class);
        Resultado<Evento> r = new EventoController(service).salvar(null, "N", "31/02/2026", "L", null);
        assertThat(r.falhou()).isTrue();
        assertThat(r.mensagem().orElseThrow()).contains("data válida");
        verify(service, never()).criar(any());
    }

    @Test
    void eventoControllerConverteFiltros() {
        EventoService service = mock(EventoService.class);
        when(service.listarCompartilhadosComigo(any())).thenReturn(List.of());
        EventoController c = new EventoController(service);
        assertThat(c.listarCompartilhados("a", "__/__/____", "01/01/2026", "l", "x").sucesso()).isTrue();
        assertThat(c.listarMeus(null, "99/99/9999", null, null).falhou()).isTrue();
    }

    @Test
    void excecoesViramMensagens() {
        EventoService service = mock(EventoService.class);
        when(service.detalhar(1)).thenThrow(new AcessoNegadoException("Sem permissão"));
        when(service.detalhar(2)).thenThrow(new DataAccessException("x", new SQLException("disk I/O")));
        when(service.detalhar(3)).thenThrow(new IllegalStateException("bug"));
        EventoController c = new EventoController(service);
        assertThat(c.detalhar(1).mensagem()).contains("Sem permissão");
        assertThat(c.detalhar(2).mensagem().orElseThrow()).contains("banco de dados").doesNotContain("disk");
        assertThat(c.detalhar(3).mensagem().orElseThrow()).contains("inesperado");
    }

    @Test
    void usuarioControllerExigeConfirmacaoDeSenhaELimpaArrays() {
        UsuarioService service = mock(UsuarioService.class);
        char[] senha = "Senha123".toCharArray();
        char[] conf = "Outra123".toCharArray();
        Resultado<?> r = new UsuarioController(service).salvar(null, "N", "login", Perfil.AUTOR, senha, conf);
        assertThat(r.mensagem().orElseThrow()).contains("confirmação");
        assertThat(senha).containsOnly('\0');
        verify(service, never()).criar(any(), any(), any(), any());
        assertThat(new UsuarioController(service).redefinirSenha(1, "a".toCharArray(), "b".toCharArray()).falhou())
                .isTrue();
    }

    @Test
    void usuarioControllerAtualizacaoNaoUsaSenha() {
        UsuarioService service = mock(UsuarioService.class);
        when(service.atualizar(5, "N", "lg", Perfil.AUTOR)).thenReturn(Fixtures.usuario(5, Perfil.AUTOR));
        UsuarioController c = new UsuarioController(service);
        assertThat(c.salvar(5L, "N", "lg", Perfil.AUTOR, new char[0], new char[0]).sucesso()).isTrue();
        when(service.definirAtivo(5, false)).thenReturn(Fixtures.usuario(5, Perfil.AUTOR).comAtivo(false));
        assertThat(c.definirAtivo(5, false).mensagem()).contains("Conta desativada.");
        assertThat(c.excluir(5).sucesso()).isTrue();
    }

    @Test
    void midiaControllerRelataFalhasParciais() {
        MidiaService service = mock(MidiaService.class);
        Path ok = Path.of("ok.png");
        Path ruim = Path.of("ruim.exe");
        when(service.adicionar(anyLong(), any(Path.class))).thenAnswer(i -> {
            if (i.getArgument(1).equals(ruim)) {
                throw new ValidacaoException("Formato não suportado");
            }
            return null;
        });
        MidiaController c = new MidiaController(service);
        Resultado<?> parcial = c.adicionar(1, List.of(ok, ruim));
        assertThat(parcial.sucesso()).isTrue();
        assertThat(parcial.mensagem().orElseThrow()).contains("1 mídia(s)").contains("ruim.exe");
        Resultado<?> falha = c.adicionar(1, List.of(ruim));
        assertThat(falha.falhou()).isTrue();
        assertThat(c.formatosAceitos()).contains("Vídeos");
    }

    @Test
    void exportacaoControllerAcrescentaExtensao() {
        assertThat(ExportacaoController.garantirExtensao(Path.of("/tmp/x"), FormatoExportacao.JSON))
                .hasFileName("x.json");
        assertThat(ExportacaoController.garantirExtensao(Path.of("/tmp/x.GEVT"), FormatoExportacao.BINARIO))
                .hasFileName("x.GEVT");
        ExportacaoService service = mock(ExportacaoService.class);
        when(service.exportar(Path.of("/tmp/y.gevt"), FormatoExportacao.BINARIO)).thenReturn(2);
        assertThat(new ExportacaoController(service).exportar(Path.of("/tmp/y"), FormatoExportacao.BINARIO).valor())
                .isEqualTo(2);
    }

    @Test
    void resultado() {
        Resultado<String> f = Resultado.falha("erro");
        assertThatThrownBy(f::valor).isInstanceOf(IllegalStateException.class);
        assertThat(f.toString()).contains("falha");
        assertThat(Resultado.ok("v").toString()).contains("ok");
        assertThat(Resultado.ok("v").mensagem()).isEmpty();
    }
}
