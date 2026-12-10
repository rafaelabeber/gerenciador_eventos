package br.edu.prj.eventos.repository;

import br.edu.prj.eventos.domain.Midia;

import java.util.List;
import java.util.Optional;

/** Persistência de mídias (metadados + conteúdo binário em BLOB). */
public interface MidiaRepository {

    Midia inserir(Midia midia, byte[] conteudo, byte[] miniatura);

    Optional<Midia> buscarPorId(long id);

    List<Midia> listarPorEvento(long eventoId);

    Optional<byte[]> buscarConteudo(long id);

    Optional<byte[]> buscarMiniatura(long id);

    boolean excluir(long id);
}
