package br.edu.prj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.exception.AutenticacaoException;
import br.edu.prj.eventos.service.security.LimitadorTentativasLogin;
import br.edu.prj.eventos.service.security.PasswordHasher;
import br.edu.prj.eventos.service.security.Sessao;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarios;
    private final PasswordHasher hasher = new PasswordHasher(1_000);
    private final Sessao sessao = new Sessao();
    private AuthService service;
    private Usuario ana;

    @BeforeEach
    void setUp() {
        service = new AuthService(usuarios, hasher, sessao,
                new LimitadorTentativasLogin(3, Duration.ofMinutes(1), Clock.systemUTC()));
        ana = new Usuario(1L, "Ana", "ana", hasher.gerarHash("Senha123".toCharArray()), Perfil.AUTOR, true, null);
    }

    @Test
    void loginValidoIniciaSessao() {
        when(usuarios.buscarPorLogin("ana")).thenReturn(Optional.of(ana));
        assertThat(service.autenticar("ana", "Senha123".toCharArray())).isEqualTo(ana);
        assertThat(sessao.exigirUsuario()).isEqualTo(ana);
    }

    @Test
    void senhaErradaELoginInexistenteTemMesmaMensagem() {
        when(usuarios.buscarPorLogin("ana")).thenReturn(Optional.of(ana));
        when(usuarios.buscarPorLogin("fantasma")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.autenticar("ana", "errada1".toCharArray()))
                .hasMessage(AuthService.MSG_CREDENCIAIS);
        assertThatThrownBy(() -> service.autenticar("fantasma", "qualquer1".toCharArray()))
                .hasMessage(AuthService.MSG_CREDENCIAIS);
        assertThat(sessao.autenticado()).isFalse();
    }

    @Test
    void camposVaziosSaoRejeitadosSemConsultarBanco() {
        assertThatThrownBy(() -> service.autenticar(" ", "x".toCharArray())).isInstanceOf(AutenticacaoException.class);
        assertThatThrownBy(() -> service.autenticar("ana", new char[0])).isInstanceOf(AutenticacaoException.class);
        assertThatThrownBy(() -> service.autenticar("ana", null)).isInstanceOf(AutenticacaoException.class);
        verify(usuarios, never()).buscarPorLogin(anyString());
    }

    @Test
    void contaDesativadaNaoAutentica() {
        when(usuarios.buscarPorLogin("ana")).thenReturn(Optional.of(ana.comAtivo(false)));
        assertThatThrownBy(() -> service.autenticar("ana", "Senha123".toCharArray()))
                .hasMessageContaining("desativada");
        assertThat(sessao.autenticado()).isFalse();
    }

    @Test
    void bloqueiaAposTentativasInvalidas() {
        when(usuarios.buscarPorLogin("ana")).thenReturn(Optional.of(ana));
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> service.autenticar("ana", "errada1".toCharArray()));
        }
        assertThatThrownBy(() -> service.autenticar("ana", "Senha123".toCharArray()))
                .hasMessageContaining("Muitas tentativas");
    }

    @Test
    void sairEncerraSessao() {
        sessao.iniciar(ana);
        service.sair();
        assertThat(sessao.autenticado()).isFalse();
        service.sair(); // idempotente
    }
}
