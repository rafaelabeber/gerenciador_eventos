package br.edu.prj.eventos.service.exception;

/** Operação conflita com o estado atual (login duplicado, compartilhamento repetido etc.). */
public class ConflitoException extends NegocioException {

    private static final long serialVersionUID = 1L;

    public ConflitoException(String mensagem) {
        super(mensagem);
    }

    public ConflitoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
