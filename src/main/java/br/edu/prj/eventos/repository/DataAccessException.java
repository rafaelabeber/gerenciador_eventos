package br.edu.prj.eventos.repository;

/** Falha de acesso a dados (encapsula {@link java.sql.SQLException} como exceção não verificada). */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    /** Indica violação de restrição de unicidade (ex.: login duplicado). */
    public boolean isViolacaoUnicidade() {
        return getCause() != null && getCause().getMessage() != null
                && getCause().getMessage().contains("UNIQUE constraint failed");
    }

    /** Indica violação de chave estrangeira (ex.: excluir autor com eventos). */
    public boolean isViolacaoChaveEstrangeira() {
        return getCause() != null && getCause().getMessage() != null
                && getCause().getMessage().contains("FOREIGN KEY constraint failed");
    }
}
