package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.controller.ExportacaoController;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.domain.FormatoExportacao;
import br.edu.prj.eventos.domain.RelatorioImportacao;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.components.Componentes;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.io.File;
import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Exportação e importação dos eventos do autor em JSON (texto) ou binário (.gevt). */
public final class ExportacaoDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    private final transient ExportacaoController controller;

    public ExportacaoDialog(Component pai, AppContext ctx) {
        super(pai, "Exportar / importar eventos", "exportacao");
        this.controller = ctx.exportacao();
        JPanel p = new JPanel(new GridLayout(0, 1, 8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        p.add(new JLabel("<html>Exporta todos os seus eventos, com mídias e compartilhamentos.<br>"
                + "A importação recria os eventos na sua conta (eventos já existentes são ignorados).</html>"));
        p.add(Componentes.botao("exportacao.json", "Exportar para JSON (texto)...", "exportar",
                e -> exportar(FormatoExportacao.JSON)));
        p.add(Componentes.botao("exportacao.binario", "Exportar para binário (.gevt)...", "exportar",
                e -> exportar(FormatoExportacao.BINARIO)));
        p.add(Componentes.botaoPrimario("exportacao.importar", "Importar arquivo (.json ou .gevt)...", "importar",
                e -> importar()));
        add(p, BorderLayout.CENTER);
        finalizarLayout();
    }

    private void exportar(FormatoExportacao formato) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Exportar eventos");
        fc.setFileFilter(new FileNameExtensionFilter(formato.descricao(), formato.extensao()));
        fc.setSelectedFile(new File("meus-eventos." + formato.extensao()));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File destino = fc.getSelectedFile();
            if (destino.exists() && !Dialogos.confirmar(this, "O arquivo já existe. Deseja sobrescrevê-lo?")) {
                return;
            }
            Resultado<Integer> r = controller.exportar(destino.toPath(), formato);
            if (Dialogos.tratar(this, r, false)) {
                Dialogos.info(this, r.valor() + " evento(s) exportado(s).\n" + r.mensagem().orElse(""));
            }
        }
    }

    private void importar() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Importar eventos");
        fc.setFileFilter(new FileNameExtensionFilter("Exportações (*.json, *.gevt)", "json", "gevt"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            Resultado<RelatorioImportacao> r = controller.importar(fc.getSelectedFile().toPath());
            if (Dialogos.tratar(this, r, false)) {
                Dialogos.info(this, r.valor().resumo());
            }
        }
    }
}
