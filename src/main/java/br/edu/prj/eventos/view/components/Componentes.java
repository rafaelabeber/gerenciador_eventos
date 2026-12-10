package br.edu.prj.eventos.view.components;

import br.edu.prj.eventos.view.Icones;
import br.edu.prj.eventos.view.Tema;

import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.text.ParseException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.text.MaskFormatter;

/** Fábrica de componentes com aparência padronizada. Todos recebem nome para os testes E2E. */
public final class Componentes {

    private Componentes() {
    }

    public static JButton botao(String nome, String texto, String icone, ActionListener acao) {
        JButton b = new JButton(texto, icone == null ? null : Icones.get(icone));
        b.setName(nome);
        b.setFocusPainted(false);
        if (acao != null) {
            b.addActionListener(acao);
        }
        return b;
    }

    /** Botão de ação principal (cor de destaque). */
    public static JButton botaoPrimario(String nome, String texto, String icone, ActionListener acao) {
        JButton b = botao(nome, texto, null, acao);
        if (icone != null) {
            b.setIcon(Icones.branco(icone));
        }
        b.putClientProperty("JButton.buttonType", "default");
        b.setBackground(Tema.PRIMARIA);
        b.setForeground(Color.WHITE);
        return b;
    }

    public static JTextField texto(String nome, int colunas, String dica) {
        JTextField t = new JTextField(colunas);
        t.setName(nome);
        t.putClientProperty("JTextField.placeholderText", dica);
        t.putClientProperty("JTextField.showClearButton", true);
        return t;
    }

    /** Campo de data com máscara dd/mm/aaaa. */
    public static JFormattedTextField data(String nome) {
        try {
            MaskFormatter mf = new MaskFormatter("##/##/####");
            mf.setPlaceholderCharacter('_');
            JFormattedTextField f = new JFormattedTextField(mf);
            f.setName(nome);
            f.setColumns(9);
            f.setFocusLostBehavior(JFormattedTextField.COMMIT);
            f.setToolTipText("dd/mm/aaaa");
            return f;
        } catch (ParseException e) {
            throw new IllegalStateException(e);
        }
    }

    public static JLabel rotulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setForeground(Tema.TEXTO_SUAVE);
        return l;
    }

    public static JPanel linha(int alinhamento) {
        JPanel p = new JPanel(new FlowLayout(alinhamento, 8, 4));
        p.setOpaque(false);
        return p;
    }

    public static JPanel cartao() {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xE2E8F0), 1, true),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        return p;
    }
}
