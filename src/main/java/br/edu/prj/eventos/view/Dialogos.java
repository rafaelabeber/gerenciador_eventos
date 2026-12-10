package br.edu.prj.eventos.view;

import br.edu.prj.eventos.controller.Resultado;

import java.awt.Component;
import javax.swing.JOptionPane;

/** Mensagens e confirmações padronizadas. */
public final class Dialogos {

    private Dialogos() {
    }

    public static void info(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Informação", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void erro(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    /** Confirmação explícita para operações destrutivas (requisito 3.1). */
    public static boolean confirmar(Component pai, String mensagem) {
        return JOptionPane.showConfirmDialog(pai, mensagem, "Confirmação",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /**
     * Exibe a mensagem do resultado (erro em caso de falha; sucesso apenas se {@code avisarSucesso}).
     * Retorna {@code true} se o resultado foi sucesso.
     */
    public static boolean tratar(Component pai, Resultado<?> r, boolean avisarSucesso) {
        if (r.falhou()) {
            erro(pai, r.mensagem().orElse("Falha na operação."));
            return false;
        }
        if (avisarSucesso) {
            r.mensagem().ifPresent(m -> info(pai, m));
        }
        return true;
    }
}
