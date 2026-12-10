package br.edu.prj.eventos.view.dialogs;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Painel de formulário em duas colunas (rótulo + campo). */
final class Formulario extends JPanel {

    private static final long serialVersionUID = 1L;
    private int linha;

    Formulario() {
        super(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
    }

    Formulario campo(String rotulo, JComponent campo) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = linha++;
        c.insets = new Insets(5, 4, 5, 8);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridx = 0;
        add(new JLabel(rotulo), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        add(campo, c);
        return this;
    }
}
