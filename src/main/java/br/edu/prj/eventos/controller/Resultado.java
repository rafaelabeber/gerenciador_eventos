package br.edu.prj.eventos.controller;

import java.util.Objects;
import java.util.Optional;

/**
 * Resposta padronizada dos controllers para as views: sucesso com valor (e mensagem opcional)
 * ou falha com mensagem compreensível. As views nunca precisam tratar exceções de negócio.
 */
public final class Resultado<T> {

    private final boolean sucesso;
    private final T valor;
    private final String mensagem;

    private Resultado(boolean sucesso, T valor, String mensagem) {
        this.sucesso = sucesso;
        this.valor = valor;
        this.mensagem = mensagem;
    }

    public static <T> Resultado<T> ok(T valor) {
        return new Resultado<>(true, valor, null);
    }

    public static <T> Resultado<T> ok(T valor, String mensagem) {
        return new Resultado<>(true, valor, mensagem);
    }

    public static <T> Resultado<T> falha(String mensagem) {
        return new Resultado<>(false, null, Objects.requireNonNull(mensagem));
    }

    public boolean sucesso() {
        return sucesso;
    }

    public boolean falhou() {
        return !sucesso;
    }

    /** Valor do sucesso; lança {@link IllegalStateException} se for falha. */
    public T valor() {
        if (!sucesso) {
            throw new IllegalStateException("Resultado de falha não possui valor: " + mensagem);
        }
        return valor;
    }

    public Optional<String> mensagem() {
        return Optional.ofNullable(mensagem);
    }

    @Override
    public String toString() {
        return sucesso ? "Resultado[ok, " + mensagem + "]" : "Resultado[falha, " + mensagem + "]";
    }
}
