package br.edu.prj.eventos.service;

import br.edu.prj.eventos.service.exception.ValidacaoException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Regras de validação de entrada reutilizadas pelos services. */
public final class Validador {

    public static final int MAX_NOME = 120;
    public static final int MAX_LOCAL = 150;
    public static final int MAX_DESCRICAO = 4000;
    public static final int MIN_SENHA = 8;
    public static final int MAX_SENHA = 128;
    public static final LocalDate DATA_MINIMA = LocalDate.of(1900, 1, 1);
    public static final LocalDate DATA_MAXIMA = LocalDate.of(2199, 12, 31);

    private static final Pattern LOGIN = Pattern.compile("[A-Za-z0-9._-]{3,40}");
    private static final Pattern CONTROLE = Pattern.compile("[\\p{Cntrl}&&[^\\r\\n\\t]]");

    private Validador() {
    }

    /** Texto obrigatório: não nulo, não vazio após trim e dentro do limite. Retorna o valor normalizado. */
    public static String obrigatorio(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) {
            throw new ValidacaoException("O campo \"" + campo + "\" é obrigatório.");
        }
        return limitar(valor.strip(), campo, max);
    }

    /** Texto opcional: retorna {@code null} quando vazio. */
    public static String opcional(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return limitar(valor.strip(), campo, max);
    }

    private static String limitar(String valor, String campo, int max) {
        if (valor.length() > max) {
            throw new ValidacaoException("O campo \"" + campo + "\" deve ter no máximo " + max + " caracteres.");
        }
        if (CONTROLE.matcher(valor).find()) {
            throw new ValidacaoException("O campo \"" + campo + "\" contém caracteres inválidos.");
        }
        return valor;
    }

    public static String login(String login) {
        String valor = obrigatorio(login, "Login", 40);
        if (!LOGIN.matcher(valor).matches()) {
            throw new ValidacaoException(
                    "O login deve ter de 3 a 40 caracteres: letras, números, ponto, hífen ou sublinhado.");
        }
        return valor;
    }

    /** Política de senha: 8 a 128 caracteres, com ao menos uma letra e um número. */
    public static void senha(char[] senha) {
        if (senha == null || senha.length == 0) {
            throw new ValidacaoException("A senha é obrigatória.");
        }
        if (senha.length < MIN_SENHA || senha.length > MAX_SENHA) {
            throw new ValidacaoException("A senha deve ter entre " + MIN_SENHA + " e " + MAX_SENHA + " caracteres.");
        }
        boolean letra = false;
        boolean numero = false;
        for (char c : senha) {
            letra |= Character.isLetter(c);
            numero |= Character.isDigit(c);
        }
        if (!letra || !numero) {
            throw new ValidacaoException("A senha deve conter ao menos uma letra e um número.");
        }
    }

    public static LocalDate data(LocalDate data) {
        if (data == null) {
            throw new ValidacaoException("O campo \"Data\" é obrigatório e deve ser uma data válida.");
        }
        if (data.isBefore(DATA_MINIMA) || data.isAfter(DATA_MAXIMA)) {
            throw new ValidacaoException("A data deve estar entre 01/01/1900 e 31/12/2199.");
        }
        return data;
    }
}
