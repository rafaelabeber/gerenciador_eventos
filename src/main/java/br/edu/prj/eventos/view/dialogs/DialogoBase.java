package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.view.Icones;

import java.awt.Component;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Base dos diálogos modais: ícone, centralização e fechamento com ESC. */
abstract class DialogoBase extends JDialog {

    private static final long serialVersionUID = 1L;

    DialogoBase(Component pai, String titulo, String nome) {
        super(janela(pai), titulo, ModalityType.APPLICATION_MODAL);
        setName(nome);
        setIconImages(Icones.iconesJanela());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private static Window janela(Component pai) {
        if (pai == null) {
            return null;
        }
        return pai instanceof Window w ? w : SwingUtilities.getWindowAncestor(pai);
    }

    /** Ajusta tamanho e posição antes de exibir. */
    void finalizarLayout() {
        pack();
        setLocationRelativeTo(getOwner());
    }
}
