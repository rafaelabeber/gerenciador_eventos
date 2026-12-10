package br.edu.prj.eventos.service.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mitiga força bruta: após {@code maxFalhas} tentativas erradas para um login, bloqueia novas
 * tentativas por {@code bloqueio}. Estado mantido em memória (instalação local).
 */
public final class LimitadorTentativasLogin {

    private final int maxFalhas;
    private final Duration bloqueio;
    private final Clock relogio;
    private final Map<String, Registro> registros = new ConcurrentHashMap<>();

    public LimitadorTentativasLogin() {
        this(5, Duration.ofSeconds(30), Clock.systemUTC());
    }

    public LimitadorTentativasLogin(int maxFalhas, Duration bloqueio, Clock relogio) {
        this.maxFalhas = maxFalhas;
        this.bloqueio = bloqueio;
        this.relogio = relogio;
    }

    /** Segundos restantes de bloqueio para o login (0 se liberado). */
    public long segundosBloqueado(String login) {
        Registro r = registros.get(chave(login));
        if (r == null || r.bloqueadoAte == null) {
            return 0;
        }
        long restante = Duration.between(relogio.instant(), r.bloqueadoAte).toSeconds();
        if (restante <= 0) {
            registros.remove(chave(login));
            return 0;
        }
        return restante + 1;
    }

    public void registrarFalha(String login) {
        registros.compute(chave(login), (k, r) -> {
            Registro novo = r == null ? new Registro() : r;
            novo.falhas++;
            if (novo.falhas >= maxFalhas) {
                novo.bloqueadoAte = relogio.instant().plus(bloqueio);
                novo.falhas = 0;
            }
            return novo;
        });
    }

    public void registrarSucesso(String login) {
        registros.remove(chave(login));
    }

    private static String chave(String login) {
        return login == null ? "" : login.trim().toLowerCase(Locale.ROOT);
    }

    private static final class Registro {
        private int falhas;
        private Instant bloqueadoAte;
    }
}
