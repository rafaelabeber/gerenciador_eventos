package br.edu.prj.eventos.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JWindow;
import javax.swing.SwingConstants;

/** Tela de abertura exibida enquanto o banco é preparado. */
public final class SplashScreen extends JWindow {

    private static final long serialVersionUID = 1L;

    private final JLabel status = new JLabel("Iniciando...", SwingConstants.CENTER);
    private final JProgressBar progresso = new JProgressBar();

    public SplashScreen(String nome, String versao) {
        JPanel fundo = new JPanel(new BorderLayout(0, 10)) {
            private static final long serialVersionUID = 1L;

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
        };
        fundo.setBorder(BorderFactory.createEmptyBorder(28, 28, 22, 28));

        JLabel logo = new JLabel(Icones.logo(112), SwingConstants.CENTER);
        JLabel titulo = new JLabel(nome, SwingConstants.CENTER);
        titulo.setFont(Tema.titulo(26f));
        titulo.setForeground(Color.WHITE);
        JLabel subtitulo = new JLabel("Versão " + versao + "  •  PRJ — Projeto de Sistemas", SwingConstants.CENTER);
        subtitulo.setForeground(new Color(255, 255, 255, 210));

        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.setOpaque(false);
        centro.add(logo, BorderLayout.NORTH);
        centro.add(titulo, BorderLayout.CENTER);
        centro.add(subtitulo, BorderLayout.SOUTH);

        status.setForeground(Color.WHITE);
        progresso.setIndeterminate(true);
        JPanel rodape = new JPanel(new BorderLayout(0, 6));
        rodape.setOpaque(false);
        rodape.add(status, BorderLayout.NORTH);
        rodape.add(progresso, BorderLayout.SOUTH);

        fundo.add(centro, BorderLayout.CENTER);
        fundo.add(rodape, BorderLayout.SOUTH);
        setContentPane(fundo);
        setSize(new Dimension(480, 340));
        setLocationRelativeTo(null);
        setIconImages(Icones.iconesJanela());
    }

    public void setStatus(String texto) {
        status.setText(texto);
    }
}
