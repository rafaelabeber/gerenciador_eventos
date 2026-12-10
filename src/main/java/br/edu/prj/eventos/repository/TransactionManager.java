package br.edu.prj.eventos.repository;

import java.util.function.Supplier;

/**
 * Abstração de transação usada pelos services. Permite que operações que envolvem vários
 * repositórios (ex.: importação) sejam atômicas, sem que os services conheçam JDBC.
 */
@FunctionalInterface
public interface TransactionManager {

    <T> T emTransacao(Supplier<T> trabalho);

    default void emTransacao(Runnable trabalho) {
        emTransacao(() -> {
            trabalho.run();
            return null;
        });
    }
}
