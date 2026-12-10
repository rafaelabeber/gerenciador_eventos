package br.edu.prj.eventos.service.exception;

/** Arquivo de importação inválido, corrompido ou incompatível. */
public class ImportacaoException extends NegocioException {

    private static final long serialVersionUID = 1L;

    public ImportacaoException(String mensagem) {
        super(mensagem);
    }

    public ImportacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
