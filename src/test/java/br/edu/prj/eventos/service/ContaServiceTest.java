package br.edu.prj.eventos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.security.PasswordHasher;
import br.edu.prj.eventos.service.security.Sessao;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContaServiceTest {

    @Mock
    private UsuarioRepository usuarios;
    private final PasswordHasher hasher = new PasswordHasher(1_000);
    private final Sessao sessao = new Sessao();
    private ContaService service;
    private Usuario vis;

    @BeforeEach
    void setUp() {
        service = new ContaService(usuarios, hasher, sessao);
        vis = new Usuario(3L, "Vis", "vis", hasher.gerarHash("Atual123".toCharArray()), Perfil.VISUALIZADOR, true, null);
        sessao.iniciar(vis);
        when(usuarios.buscarPorId(3)).thenReturn(Optional.of(vis));
    }

    @Test
    void atualizaNomeMantendoPerfilELogin() {
        when(usuarios.salvar(any())).thenAnswer(i -> i.getArgument(0));
        Usuario u = service.atualizarMeuNome("Novo Nome");
        assertThat(u.nome()).isEqualTo("Novo Nome");
        assertThat(u.perfil()).isEqualTo(Perfil.VISUALIZADOR);
        assertThat(sessao.exigirUsuario().nome()).isEqualTo("Novo Nome");
    }

    @Test
    void alteraSenhaComSenhaAtualCorreta() {
        when(usuarios.salvar(any())).thenAnswer(i -> i.getArgument(0));
        service.alterarMinhaSenha("Atual123".toCharArray(), "Nova12345".toCharArray(), "Nova12345".toCharArray());
        assertThat(hasher.verificar("Nova12345".toCharArray(), sessao.exigirUsuario().senhaHash())).isTrue();
    }

    @Test
    void rejeitaSenhaAtualErradaConfirmacaoDiferenteEMesmaSenha() {
        assertThatThrownBy(() -> service.alterarMinhaSenha("errada".toCharArray(), "Nova12345".toCharArray(),
                "Nova12345".toCharArray())).hasMessageContaining("atual");
        assertThatThrownBy(() -> service.alterarMinhaSenha("Atual123".toCharArray(), "Nova12345".toCharArray(),
                "Outra1234".toCharArray())).hasMessageContaining("confirmação");
        assertThatThrownBy(() -> service.alterarMinhaSenha("Atual123".toCharArray(), "Atual123".toCharArray(),
                "Atual123".toCharArray())).hasMessageContaining("diferente");
        assertThatThrownBy(() -> service.alterarMinhaSenha("Atual123".toCharArray(), "fraca".toCharArray(),
                "fraca".toCharArray())).hasMessageContaining("senha");
    }
}
