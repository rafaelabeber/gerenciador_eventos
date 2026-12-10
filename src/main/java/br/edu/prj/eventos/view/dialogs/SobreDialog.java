package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.config.AppConfig;
import br.edu.prj.eventos.view.Icones;
import br.edu.prj.eventos.view.components.CabecalhoPanel;

import java.awt.BorderLayout;
import java.awt.Component;
import java.util.Properties;
import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.JScrollPane;

/** Tela "Sobre": nome, versão, integrantes, tecnologias e informações do trabalho. */
public final class SobreDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    public SobreDialog(Component pai, AppConfig config) {
        super(pai, "Sobre", "sobre");
        Properties p = config.informacoes();
        String html = "<html><body style='font-family:sans-serif;padding:8px'>"
                + "<p>" + esc(p.getProperty("app.descricao", "")) + "</p>"
                + "<p><b>Versão:</b> " + esc(config.versao()) + "<br>"
                + "<b>Disciplina:</b> " + esc(p.getProperty("app.disciplina", "")) + "<br>"
                + "<b>Entrega:</b> " + esc(p.getProperty("app.entrega", "")) + "</p>"
                + "<p><b>Integrantes:</b></p>" + lista(p.getProperty("app.integrantes", ""))
                + "<p><b>Tecnologias:</b></p>" + lista(p.getProperty("app.tecnologias", ""))
                + "<p><b>Desenvolvimento assistido por IA:</b> " + esc(p.getProperty("app.agentes", "")) + "</p>"
                + "<p><b>Dados locais:</b> " + esc(config.diretorioDados().toString()) + "</p>"
                + "</body></html>";
        JEditorPane texto = new JEditorPane("text/html", html);
        texto.setName("sobre.texto");
        texto.setEditable(false);
        texto.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JScrollPane sp = new JScrollPane(texto);
        sp.setPreferredSize(new java.awt.Dimension(520, 420));
        add(new CabecalhoPanel(config.nomeAplicacao(), "Versão " + config.versao(), Icones.logo(56)),
                BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);
        finalizarLayout();
    }

    private static String lista(String itens) {
        StringBuilder sb = new StringBuilder("<ul>");
        for (String i : itens.split(";")) {
            if (!i.isBlank()) {
                sb.append("<li>").append(esc(i.strip())).append("</li>");
            }
        }
        return sb.append("</ul>").toString();
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
