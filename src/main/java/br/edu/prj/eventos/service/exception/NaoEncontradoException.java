package br.edu.prj.eventos.service.exception;

/** Registro inexistente (ou invisível ao usuário, para não revelar sua existência). */
public class NaoEncontradoException extends NegocioException {

    private static final long serialVersionUID = 1L;

    public NaoEncontradoException(String mensagem) {
        super(mensagem);
    }

    public NaoEncontradoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
