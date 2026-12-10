package br.edu.prj.eventos.repository;

import br.edu.prj.eventos.domain.FiltroUsuario;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;

import java.util.List;
import java.util.Optional;

/** Persistência de usuários. */
public interface UsuarioRepository {

    /** Insere (id nulo) ou atualiza o usuário, retornando-o com id. */
    Usuario salvar(Usuario usuario);

    Optional<Usuario> buscarPorId(long id);

    /** Busca por login, sem diferenciar maiúsculas/minúsculas. */
    Optional<Usuario> buscarPorLogin(String login);

    List<Usuario> listar(FiltroUsuario filtro);

    List<Usuario> listarAtivosPorPerfil(Perfil perfil);

    long contar();

    long contarAdministradoresAtivos();

    boolean excluir(long id);
}
