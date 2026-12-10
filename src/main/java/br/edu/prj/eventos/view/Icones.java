package br.edu.prj.eventos.view;

import com.formdev.flatlaf.extras.FlatSVGIcon;

import java.awt.Image;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;

/** Acesso aos ícones (SVG em /icons) e ao ícone da aplicação (PNG em /images). */
public final class Icones {

    private Icones() {
    }

    public static Icon get(String nome) {
        return get(nome, 16);
    }

    public static Icon get(String nome, int tamanho) {
        return new FlatSVGIcon("icons/" + nome + ".svg", tamanho, tamanho);
    }

    /** Ícone monocromático branco, para botões com fundo colorido. */
    public static Icon branco(String nome) {
        FlatSVGIcon icone = new FlatSVGIcon("icons/" + nome + ".svg", 16, 16);
        icone.setColorFilter(new FlatSVGIcon.ColorFilter(c -> java.awt.Color.WHITE));
        return icone;
    }

    /** Ícone da aplicação em vários tamanhos, para janelas e barra de tarefas. */
    public static List<Image> iconesJanela() {
        List<Image> lista = new ArrayList<>();
        for (int t : new int[] {16, 32, 48, 64, 128, 256}) {
            Image img = imagem("/images/app-icon-" + t + ".png");
            if (img != null) {
                lista.add(img);
            }
        }
        return lista;
    }

    public static ImageIcon logo(int tamanho) {
        Image img = imagem("/images/app-icon-256.png");
        return img == null ? new ImageIcon() : new ImageIcon(img.getScaledInstance(tamanho, tamanho, Image.SCALE_SMOOTH));
    }

    private static Image imagem(String caminho) {
        try (var in = Icones.class.getResourceAsStream(caminho)) {
            return in == null ? null : ImageIO.read(in);
        } catch (java.io.IOException e) {
            return null;
        }
    }
}
