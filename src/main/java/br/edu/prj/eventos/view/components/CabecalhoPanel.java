package br.edu.prj.eventos.view.components;

import br.edu.prj.eventos.view.Tema;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Faixa de título com gradiente da identidade visual. */
public class CabecalhoPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel titulo = new JLabel();
    private final JLabel subtitulo = new JLabel();

    public CabecalhoPanel(String textoTitulo, String textoSubtitulo, Icon icone) {
        super(new BorderLayout(12, 0));
        setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        titulo.setText(textoTitulo);
        titulo.setFont(Tema.titulo(20f));
        titulo.setForeground(Color.WHITE);
        subtitulo.setText(textoSubtitulo);
        subtitulo.setForeground(new Color(255, 255, 255, 220));
        JPanel textos = new JPanel(new BorderLayout());
        textos.setOpaque(false);
        textos.add(titulo, BorderLayout.NORTH);
        textos.add(subtitulo, BorderLayout.SOUTH);
        if (icone != null) {
            add(new JLabel(icone), BorderLayout.WEST);
        }
        add(textos, BorderLayout.CENTER);
    }

    public void setSubtitulo(String texto) {
        subtitulo.setText(texto);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setPaint(new GradientPaint(0, 0, Tema.PRIMARIA, getWidth(), getHeight(), Tema.SECUNDARIA));
            g2.fillRect(0, 0, getWidth(), getHeight());
        } finally {
            g2.dispose();
        }
    }
}
