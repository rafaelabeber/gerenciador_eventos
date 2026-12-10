package br.edu.prj.eventos.view.components;

import br.edu.prj.eventos.controller.MidiaController;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.domain.Midia;
import br.edu.prj.eventos.domain.TipoMidia;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.Icones;
import br.edu.prj.eventos.view.dialogs.ImagemDialog;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Galeria de mídias de um evento: miniaturas das imagens (duplo clique amplia) e lista de vídeos
 * (reprodução pelo player do sistema). No modo editável permite adicionar e remover mídias.
 */
public final class GaleriaMidiasPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient MidiaController controller;
    private final long eventoId;
    private final DefaultListModel<Midia> imagens = new DefaultListModel<>();
    private final DefaultListModel<Midia> videos = new DefaultListModel<>();
    private final JList<Midia> listaImagens = new JList<>(imagens);
    private final JList<Midia> listaVideos = new JList<>(videos);
    private final transient Map<Long, Icon> cacheMiniaturas = new HashMap<>();
    private final JLabel resumo = new JLabel();

    public GaleriaMidiasPanel(MidiaController controller, long eventoId, boolean editavel) {
        super(new BorderLayout(0, 6));
        this.controller = controller;
        this.eventoId = eventoId;
        setOpaque(false);

        listaImagens.setName("galeria.imagens");
        listaImagens.setLayoutOrientation(JList.HORIZONTAL_WRAP);
        listaImagens.setVisibleRowCount(-1);
        listaImagens.setFixedCellWidth(180);
        listaImagens.setFixedCellHeight(160);
        listaImagens.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaImagens.setCellRenderer(new RendererImagem());
        listaVideos.setName("galeria.videos");
        listaVideos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaVideos.setCellRenderer(new RendererVideo());
        aoDuploClique(listaImagens, this::ampliar);
        aoDuploClique(listaVideos, this::reproduzir);
        // seleção exclusiva entre as listas, para "Remover selecionada" ser inequívoco
        listaImagens.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && listaImagens.getSelectedIndex() >= 0) {
                listaVideos.clearSelection();
            }
        });
        listaVideos.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && listaVideos.getSelectedIndex() >= 0) {
                listaImagens.clearSelection();
            }
        });

        JScrollPane spImagens = new JScrollPane(listaImagens);
        spImagens.setBorder(BorderFactory.createTitledBorder("Imagens (duplo clique para ampliar)"));
        spImagens.setPreferredSize(new Dimension(620, 300));
        JScrollPane spVideos = new JScrollPane(listaVideos);
        spVideos.setBorder(BorderFactory.createTitledBorder("Vídeos (duplo clique para reproduzir)"));
        spVideos.setPreferredSize(new Dimension(620, 120));

        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.setOpaque(false);
        centro.add(spImagens, BorderLayout.CENTER);
        centro.add(spVideos, BorderLayout.SOUTH);

        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        acoes.setOpaque(false);
        acoes.add(Componentes.botao("galeria.ampliar", "Ampliar imagem", "imagem", e -> ampliar()));
        acoes.add(Componentes.botao("galeria.reproduzir", "Reproduzir vídeo", "reproduzir", e -> reproduzir()));
        if (editavel) {
            acoes.add(Componentes.botaoPrimario("galeria.adicionar", "Adicionar mídias...", "adicionar",
                    e -> adicionar()));
            acoes.add(Componentes.botao("galeria.remover", "Remover selecionada", "excluir", e -> remover()));
        }
        JPanel rodape = new JPanel(new GridLayout(2, 1));
        rodape.setOpaque(false);
        rodape.add(acoes);
        resumo.setForeground(br.edu.prj.eventos.view.Tema.TEXTO_SUAVE);
        rodape.add(resumo);

        add(centro, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
        carregar();
    }

    public void carregar() {
        Resultado<List<Midia>> r = controller.listar(eventoId);
        imagens.clear();
        videos.clear();
        if (!Dialogos.tratar(this, r, false)) {
            return;
        }
        for (Midia m : r.valor()) {
            (m.tipo() == TipoMidia.IMAGEM ? imagens : videos).addElement(m);
        }
        resumo.setText(imagens.size() + " imagem(ns), " + videos.size() + " vídeo(s).  " + controller.formatosAceitos());
    }

    private Optional<Midia> selecionada() {
        Midia m = listaImagens.getSelectedValue();
        if (m == null) {
            m = listaVideos.getSelectedValue();
        }
        return Optional.ofNullable(m);
    }

    private void ampliar() {
        Midia m = listaImagens.getSelectedValue();
        if (m == null) {
            Dialogos.erro(this, "Selecione uma imagem.");
            return;
        }
        Resultado<byte[]> r = controller.conteudo(m.id());
        if (Dialogos.tratar(this, r, false)) {
            new ImagemDialog(this, m.nomeArquivo(), r.valor()).setVisible(true);
        }
    }

    private void reproduzir() {
        Midia m = listaVideos.getSelectedValue();
        if (m == null) {
            Dialogos.erro(this, "Selecione um vídeo.");
            return;
        }
        Resultado<Path> r = controller.prepararReproducao(m.id());
        if (!Dialogos.tratar(this, r, false)) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(r.valor().toFile());
            } else {
                Dialogos.info(this, "Abra o vídeo no seu reprodutor:\n" + r.valor());
            }
        } catch (IOException | UnsupportedOperationException e) {
            Dialogos.erro(this, "Nenhum reprodutor de vídeo disponível. O arquivo foi salvo em:\n" + r.valor());
        }
    }

    private void adicionar() {
        JFileChooser fc = new JFileChooser();
        fc.setName("galeria.seletor");
        fc.setDialogTitle("Selecionar imagens e vídeos");
        fc.setMultiSelectionEnabled(true);
        String[] img = controller.extensoesAceitas(TipoMidia.IMAGEM);
        String[] vid = controller.extensoesAceitas(TipoMidia.VIDEO);
        String[] todas = java.util.stream.Stream.concat(java.util.Arrays.stream(img), java.util.Arrays.stream(vid))
                .toArray(String[]::new);
        fc.setFileFilter(new FileNameExtensionFilter("Imagens e vídeos", todas));
        fc.addChoosableFileFilter(new FileNameExtensionFilter("Imagens", img));
        fc.addChoosableFileFilter(new FileNameExtensionFilter("Vídeos", vid));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        List<Path> arquivos = java.util.Arrays.stream(fc.getSelectedFiles()).map(File::toPath).toList();
        Resultado<List<Midia>> r = controller.adicionar(eventoId, arquivos);
        Dialogos.tratar(this, r, true);
        carregar();
    }

    private void remover() {
        selecionada().ifPresentOrElse(m -> {
            if (Dialogos.confirmar(this, "Remover a mídia \"" + m.nomeArquivo() + "\" deste evento?")
                    && Dialogos.tratar(this, controller.remover(m.id()), false)) {
                cacheMiniaturas.remove(m.id());
                carregar();
            }
        }, () -> Dialogos.erro(this, "Selecione uma mídia para remover."));
    }

    private Icon miniatura(Midia m) {
        return cacheMiniaturas.computeIfAbsent(m.id(), id -> {
            Resultado<Optional<byte[]>> r = controller.miniatura(id);
            if (r.sucesso() && r.valor().isPresent()) {
                return new ImageIcon(r.valor().get());
            }
            return Icones.get("imagem", 64);
        });
    }

    private static void aoDuploClique(JList<Midia> lista, Runnable acao) {
        lista.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && lista.getSelectedIndex() >= 0) {
                    acao.run();
                }
            }
        });
    }

    static String tamanho(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format(java.util.Locale.ROOT, "%.1f KB", bytes / 1024.0);
        }
        return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024));
    }

    private final class RendererImagem extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean foco) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, sel, foco);
            Midia m = (Midia) value;
            l.setIcon(miniatura(m));
            l.setText(m.nomeArquivo());
            l.setHorizontalTextPosition(SwingConstants.CENTER);
            l.setVerticalTextPosition(SwingConstants.BOTTOM);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            l.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            return l;
        }
    }

    private static final class RendererVideo extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean foco) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, sel, foco);
            Midia m = (Midia) value;
            l.setIcon(Icones.get("video", 20));
            l.setText(m.nomeArquivo() + "  —  " + m.mimeType() + ", " + tamanho(m.tamanhoBytes()));
            return l;
        }
    }
}
