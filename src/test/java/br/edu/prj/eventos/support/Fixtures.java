package br.edu.prj.eventos.support;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import javax.imageio.ImageIO;

/** Objetos de teste reutilizáveis. */
public final class Fixtures {

    private Fixtures() {
    }

    public static Usuario usuario(long id, Perfil perfil) {
        return new Usuario(id, "Usuário " + id, "user" + id, "hash", perfil, true, null);
    }

    public static Evento evento(long id, long autorId) {
        return new Evento(id, "Evento " + id, LocalDate.of(2026, 5, 1), "Local", null, autorId, "Autor", null, null);
    }

    public static byte[] png(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, w, h);
        g.dispose();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Cabeçalho mínimo de MP4 (caixa ftyp) — suficiente para a validação por assinatura. */
    public static byte[] mp4() {
        byte[] b = new byte[64];
        byte[] cab = {0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
        System.arraycopy(cab, 0, b, 0, cab.length);
        return b;
    }
}
