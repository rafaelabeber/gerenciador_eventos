package br.edu.prj.eventos.service.security;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash de senhas com PBKDF2-HMAC-SHA256 e salt aleatório de 16 bytes por senha.
 * Formato armazenado: {@code pbkdf2-sha256$<iteracoes>$<salt base64>$<hash base64>}.
 * A comparação é feita em tempo constante ({@link MessageDigest#isEqual}).
 */
public final class PasswordHasher {

    /** Iterações padrão (recomendação OWASP para PBKDF2-HMAC-SHA256 é da ordem de centenas de milhares). */
    public static final int ITERACOES_PADRAO = 310_000;
    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final String PREFIXO = "pbkdf2-sha256";
    private static final int TAMANHO_SALT = 16;
    private static final int TAMANHO_HASH_BITS = 256;

    private final int iteracoes;
    private final SecureRandom random = new SecureRandom();

    public PasswordHasher() {
        this(ITERACOES_PADRAO);
    }

    /** Permite reduzir iterações em testes; nunca use valores baixos em produção. */
    public PasswordHasher(int iteracoes) {
        if (iteracoes < 1_000) {
            throw new IllegalArgumentException("Número de iterações muito baixo: " + iteracoes);
        }
        this.iteracoes = iteracoes;
    }

    public String gerarHash(char[] senha) {
        byte[] salt = new byte[TAMANHO_SALT];
        random.nextBytes(salt);
        byte[] hash = derivar(senha, salt, iteracoes);
        Base64.Encoder b64 = Base64.getEncoder();
        return PREFIXO + "$" + iteracoes + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(hash);
    }

    public boolean verificar(char[] senha, String armazenado) {
        if (senha == null || armazenado == null) {
            return false;
        }
        String[] partes = armazenado.split("\\$");
        if (partes.length != 4 || !PREFIXO.equals(partes[0])) {
            return false;
        }
        try {
            int iter = Integer.parseInt(partes[1]);
            byte[] salt = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            byte[] calculado = derivar(senha, salt, iter);
            return MessageDigest.isEqual(esperado, calculado);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derivar(char[] senha, byte[] salt, int iteracoes) {
        PBEKeySpec spec = new PBEKeySpec(senha, salt, iteracoes, TAMANHO_HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Algoritmo de hash indisponível: " + ALGORITMO, e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Utilitário para zerar arrays de senha após o uso. */
    public static void limpar(char[] senha) {
        if (senha != null) {
            Arrays.fill(senha, '\0');
        }
    }

}
