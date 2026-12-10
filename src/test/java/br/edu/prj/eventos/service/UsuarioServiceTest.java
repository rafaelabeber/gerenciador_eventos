package br.edu.prj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.edu.prj.eventos.domain.FiltroUsuario;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;
import br.edu.prj.eventos.repository.EventoRepository;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.exception.AcessoNegadoException;
import br.edu.prj.eventos.service.exception.ConflitoException;
import br.edu.prj.eventos.service.exception.NaoEncontradoException;
import br.edu.prj.eventos.service.exception.ValidacaoException;
import br.edu.prj.eventos.service.security.PasswordHasher;
import br.edu.prj.eventos.service.security.Sessao;
import br.edu.prj.eventos.support.Fixtures;
import br.edu.prj.eventos.support.TxDireto;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private EventoRepository eventos;
    @Mock
    private CompartilhamentoRepository compartilhamentos;
    private final PasswordHasher hasher = new PasswordHasher(1_000);
    private final Sessao sessao = new Sessao();
    private UsuarioService service;
    private final Usuario admin = Fixtures.usuario(1, Perfil.ADMINISTRADOR);

    @BeforeEach
    void setUp() {
        service = new UsuarioService(usuarios, eventos, compartilhamentos, hasher, sessao, new TxDireto());
        sessao.iniciar(admin);
    }

    @Test
    void apenasAdministradorGerenciaUsuarios() {
        sessao.iniciar(Fixtures.usuario(2, Perfil.AUTOR));
        assertThatThrownBy(() -> service.listar(FiltroUsuario.vazio())).isInstanceOf(AcessoNegadoException.class);
        assertThatThrownBy(() -> service.criar("X", "xxx", "abc12345".toCharArray(), Perfil.AUTOR))
                .isInstanceOf(AcessoNegadoException.class);
        assertThatThrownBy(() -> service.excluir(3)).isInstanceOf(AcessoNegadoException.class);
        verify(usuarios, never()).salvar(any());
    }

    @Test
    void criarGravaHashENuncaSenhaPura() {
        when(usuarios.buscarPorLogin("maria")).thenReturn(Optional.empty());
        when(usuarios.salvar(any())).thenAnswer(i -> ((Usuario) i.getArgument(0)).comId(10L));
        Usuario u = service.criar(" Maria ", "maria", "Segura123".toCharArray(), Perfil.VISUALIZADOR);
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).salvar(captor.capture());
        assertThat(captor.getValue().nome()).isEqualTo("Maria");
        assertThat(captor.getValue().senhaHash()).doesNotContain("Segura123").startsWith("pbkdf2");
        assertThat(u.id()).isEqualTo(10L);
    }

    @Test
    void loginDuplicadoGeraConflito() {
        when(usuarios.buscarPorLogin("ana")).thenReturn(Optional.of(Fixtures.usuario(5, Perfil.AUTOR)));
        assertThatThrownBy(() -> service.criar("Ana", "ana", "Segura123".toCharArray(), Perfil.AUTOR))
                .isInstanceOf(ConflitoException.class).hasMessageContaining("já está em uso");
    }

    @Test
    void criarValidaCampos() {
        assertThatThrownBy(() -> service.criar("", "ana", "Segura123".toCharArray(), Perfil.AUTOR))
                .isInstanceOf(ValidacaoException.class);
        assertThatThrownBy(() -> service.criar("Ana", "ana", "Segura123".toCharArray(), null))
                .hasMessageContaining("Perfil");
        assertThatThrownBy(() -> service.criar("Ana", "ana", "curta".toCharArray(), Perfil.AUTOR))
                .hasMessageContaining("senha");
    }

    @Test
    void naoPodeExcluirOuDesativarASiMesmo() {
        when(usuarios.buscarPorId(1)).thenReturn(Optional.of(admin));
        assertThatThrownBy(() -> service.excluir(1)).hasMessageContaining("própria conta");
        assertThatThrownBy(() -> service.definirAtivo(1, false)).hasMessageContaining("própria conta");
    }

    @Test
    void autorComEventosNaoPodeSerExcluido() {
        when(usuarios.buscarPorId(2)).thenReturn(Optional.of(Fixtures.usuario(2, Perfil.AUTOR)));
        when(eventos.contarPorAutor(2)).thenReturn(3L);
        assertThatThrownBy(() -> service.excluir(2)).isInstanceOf(ConflitoException.class)
                .hasMessageContaining("Desative");
        verify(usuarios, never()).excluir(anyLong());
    }

    @Test
    void excluiUsuarioSemEventos() {
        when(usuarios.buscarPorId(3)).thenReturn(Optional.of(Fixtures.usuario(3, Perfil.VISUALIZADOR)));
        service.excluir(3);
        verify(usuarios).excluir(3);
    }

    @Test
    void mantemAoMenosUmAdministradorAtivo() {
        Usuario outroAdmin = Fixtures.usuario(4, Perfil.ADMINISTRADOR);
        when(usuarios.buscarPorId(4)).thenReturn(Optional.of(outroAdmin));
        when(usuarios.contarAdministradoresAtivos()).thenReturn(1L);
        assertThatThrownBy(() -> service.definirAtivo(4, false)).hasMessageContaining("administrador ativo");
    }

    @Test
    void naoAlteraProprioPerfil() {
        when(usuarios.buscarPorId(1)).thenReturn(Optional.of(admin));
        when(usuarios.buscarPorLogin("user1")).thenReturn(Optional.of(admin));
        assertThatThrownBy(() -> service.atualizar(1, "Adm", "user1", Perfil.AUTOR))
                .hasMessageContaining("próprio perfil");
    }

    @Test
    void trocaDePerfilBloqueadaSeHaDadosVinculados() {
        Usuario autor = Fixtures.usuario(2, Perfil.AUTOR);
        when(usuarios.buscarPorId(2)).thenReturn(Optional.of(autor));
        when(usuarios.buscarPorLogin("user2")).thenReturn(Optional.of(autor));
        when(eventos.contarPorAutor(2)).thenReturn(1L);
        assertThatThrownBy(() -> service.atualizar(2, "A", "user2", Perfil.VISUALIZADOR))
                .isInstanceOf(ConflitoException.class);

        Usuario vis = Fixtures.usuario(3, Perfil.VISUALIZADOR);
        when(usuarios.buscarPorId(3)).thenReturn(Optional.of(vis));
        when(usuarios.buscarPorLogin("user3")).thenReturn(Optional.of(vis));
        when(compartilhamentos.contarPorVisualizador(3)).thenReturn(2L);
        assertThatThrownBy(() -> service.atualizar(3, "V", "user3", Perfil.AUTOR))
                .isInstanceOf(ConflitoException.class).hasMessageContaining("revogue");
    }

    @Test
    void atualizaDadosERedefineSenha() {
        Usuario vis = Fixtures.usuario(3, Perfil.VISUALIZADOR);
        when(usuarios.buscarPorId(3)).thenReturn(Optional.of(vis));
        when(usuarios.buscarPorLogin("novo.login")).thenReturn(Optional.empty());
        when(usuarios.salvar(any())).thenAnswer(i -> i.getArgument(0));
        assertThat(service.atualizar(3, "Novo Nome", "novo.login", Perfil.VISUALIZADOR).login())
                .isEqualTo("novo.login");
        service.redefinirSenha(3, "Outra1234".toCharArray());
        verify(usuarios, org.mockito.Mockito.times(2)).salvar(any());
        assertThat(service.definirAtivo(3, false).ativo()).isFalse();
    }

    @Test
    void buscarInexistente() {
        when(usuarios.buscarPorId(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.buscar(99)).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    void listarDelegaFiltro() {
        FiltroUsuario f = new FiltroUsuario("a", null, Perfil.AUTOR);
        when(usuarios.listar(f)).thenReturn(List.of(admin));
        assertThat(service.listar(f)).containsExactly(admin);
    }
}
