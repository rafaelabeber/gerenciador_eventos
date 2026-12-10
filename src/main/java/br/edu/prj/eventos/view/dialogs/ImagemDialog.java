package br.edu.prj.eventos.view.dialogs;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/** Visualização ampliada de uma imagem (ajustada à tela, com rolagem quando necessário). */
public final class ImagemDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    public ImagemDialog(Component pai, String titulo, byte[] conteudo) {
        super(pai, "Imagem — " + titulo, "imagemAmpliada");
        JLabel label = new JLabel("", SwingConstants.CENTER);
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(conteudo));
            if (img == null) {
                label.setText("Não foi possível exibir a imagem.");
            } else {
                Dimension tela = Toolkit.getDefaultToolkit().getScreenSize();
                double escala = Math.min(1.0, Math.min((tela.width * 0.8) / img.getWidth(),
                        (tela.height * 0.8) / img.getHeight()));
                Image exibida = escala < 1.0
                        ? img.getScaledInstance((int) (img.getWidth() * escala), (int) (img.getHeight() * escala),
                        Image.SCALE_SMOOTH)
                        : img;
                label.setIcon(new ImageIcon(exibida));
            }
        } catch (IOException e) {
            label.setText("Não foi possível exibir a imagem.");
        }
        add(new JScrollPane(label), BorderLayout.CENTER);
        finalizarLayout();
    }
}
