package br.edu.prj.eventos.service.exception;

/** Entrada inválida (campo obrigatório, formato, tamanho etc.). */
public class ValidacaoException extends NegocioException {

    private static final long serialVersionUID = 1L;

    public ValidacaoException(String mensagem) {
        super(mensagem);
    }

    public ValidacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
