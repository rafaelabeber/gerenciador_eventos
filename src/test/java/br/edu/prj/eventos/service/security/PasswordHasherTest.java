package br.edu.prj.eventos.service.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher(1_000);

    @Test
    @DisplayName("gera hash no formato pbkdf2 sem conter a senha em texto puro")
    void hashNaoContemSenha() {
        String hash = hasher.gerarHash("Segredo123".toCharArray());
        assertThat(hash).startsWith("pbkdf2-sha256$1000$").doesNotContain("Segredo123");
        assertThat(hash.split("\\$")).hasSize(4);
    }

    @Test
    @DisplayName("salt aleatório: a mesma senha gera hashes diferentes")
    void saltAleatorio() {
        assertThat(hasher.gerarHash("abc12345".toCharArray())).isNotEqualTo(hasher.gerarHash("abc12345".toCharArray()));
    }

    @Test
    void verificaSenhaCorretaEIncorreta() {
        String hash = hasher.gerarHash("Senha123".toCharArray());
        assertThat(hasher.verificar("Senha123".toCharArray(), hash)).isTrue();
        assertThat(hasher.verificar("senha123".toCharArray(), hash)).isFalse();
        assertThat(hasher.verificar("".toCharArray(), hash)).isFalse();
    }

    @Test
    @DisplayName("hash armazenado malformado ou nulo nunca é aceito")
    void hashMalformado() {
        assertThat(hasher.verificar("x".toCharArray(), null)).isFalse();
        assertThat(hasher.verificar(null, "pbkdf2-sha256$1000$a$b")).isFalse();
        assertThat(hasher.verificar("x".toCharArray(), "texto-puro")).isFalse();
        assertThat(hasher.verificar("x".toCharArray(), "md5$1$abc$def")).isFalse();
        assertThat(hasher.verificar("x".toCharArray(), "pbkdf2-sha256$NaN$AAAA$AAAA")).isFalse();
        assertThat(hasher.verificar("x".toCharArray(), "pbkdf2-sha256$1000$***$***")).isFalse();
    }

    @Test
    void rejeitaIteracoesBaixas() {
        assertThatThrownBy(() -> new PasswordHasher(10)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void limparZeraArray() {
        char[] senha = "abc".toCharArray();
        PasswordHasher.limpar(senha);
        assertThat(senha).containsOnly('\0');
        PasswordHasher.limpar(null); // não lança
    }
}
