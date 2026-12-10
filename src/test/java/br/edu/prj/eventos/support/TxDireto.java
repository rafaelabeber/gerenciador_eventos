package br.edu.prj.eventos.support;

import br.edu.prj.eventos.repository.TransactionManager;

import java.util.function.Supplier;

/** Transação "falsa" para testes unitários: apenas executa o trabalho. */
public final class TxDireto implements TransactionManager {
    @Override
    public <T> T emTransacao(Supplier<T> trabalho) {
        return trabalho.get();
    }
}
