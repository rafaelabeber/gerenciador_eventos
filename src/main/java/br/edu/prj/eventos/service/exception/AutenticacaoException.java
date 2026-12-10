package br.edu.prj.eventos.service.exception;

/** Falha de autenticação ou sessão inexistente. */
public class AutenticacaoException extends NegocioException {

    private static final long serialVersionUID = 1L;

    public AutenticacaoException(String mensagem) {
        super(mensagem);
    }

    public AutenticacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
