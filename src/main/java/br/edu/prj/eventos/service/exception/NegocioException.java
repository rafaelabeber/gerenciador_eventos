package br.edu.prj.eventos.service.exception;

/**
 * Base das exceções de regra de negócio. A mensagem é sempre compreensível pelo usuário final
 * e pode ser exibida diretamente pela interface.
 */
public class NegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NegocioException(String mensagem) {
        super(mensagem);
    }

    public NegocioException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
