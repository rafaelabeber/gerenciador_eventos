package br.edu.prj.eventos.service.io;

import br.edu.prj.eventos.domain.FormatoExportacao;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Serializa/deserializa um {@link PacoteExportacao} em um formato específico. */
public interface CodecExportacao {

    FormatoExportacao formato();

    void escrever(PacoteExportacao pacote, OutputStream saida) throws IOException;

    /**
     * Lê o pacote. Deve lançar {@link br.edu.prj.eventos.service.exception.ImportacaoException}
     * com mensagem compreensível quando o conteúdo for inválido.
     */
    PacoteExportacao ler(InputStream entrada) throws IOException;
}
