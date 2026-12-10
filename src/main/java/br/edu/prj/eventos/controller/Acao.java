package br.edu.prj.eventos.controller;

import br.edu.prj.eventos.repository.DataAccessException;
import br.edu.prj.eventos.service.exception.NegocioException;

import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Executa uma ação de controller convertendo exceções em {@link Resultado} com mensagens amigáveis. */
final class Acao {

    private static final Logger LOG = LoggerFactory.getLogger(Acao.class);

    private Acao() {
    }

    static <T> Resultado<T> executar(Supplier<T> acao) {
        return executar(acao, null);
    }

    static <T> Resultado<T> executar(Supplier<T> acao, String mensagemSucesso) {
        try {
            return Resultado.ok(acao.get(), mensagemSucesso);
        } catch (NegocioException e) {
            LOG.debug("Regra de negócio: {}", e.getMessage());
            return Resultado.falha(e.getMessage());
        } catch (DataAccessException e) {
            LOG.error("Erro de banco de dados", e);
            return Resultado.falha("Erro ao acessar o banco de dados. Consulte o log para detalhes.");
        } catch (RuntimeException e) {
            LOG.error("Erro inesperado", e);
            return Resultado.falha("Ocorreu um erro inesperado: " + e.getClass().getSimpleName()
                    + ". Consulte o log para detalhes.");
        }
    }

    static Resultado<Void> executar(Runnable acao, String mensagemSucesso) {
        return executar(() -> {
            acao.run();
            return null;
        }, mensagemSucesso);
    }
}
