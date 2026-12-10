package br.edu.prj.eventos.view;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import java.awt.Color;
import java.awt.Font;
import java.util.Map;
import javax.swing.UIManager;

/** Identidade visual da aplicação: paleta, fontes e configuração do FlatLaf. */
public final class Tema {

    public static final Color PRIMARIA = new Color(0x2563EB);
    public static final Color SECUNDARIA = new Color(0x0D9488);
    public static final Color DESTAQUE = new Color(0xF97316);
    public static final Color FUNDO = new Color(0xF8FAFC);
    public static final Color TEXTO_SUAVE = new Color(0x64748B);
    public static final Color ERRO = new Color(0xDC2626);

    private Tema() {
    }

    public static void aplicar() {
        FlatLaf.setGlobalExtraDefaults(Map.of(
                "@accentColor", "#2563EB",
                "Component.arc", "10",
                "Button.arc", "10",
                "TextComponent.arc", "8",
                "Component.focusWidth", "1",
                "ScrollBar.showButtons", "false",
                "Table.showHorizontalLines", "true",
                "Table.intercellSpacing", "0,1",
                "TabbedPane.tabHeight", "36",
                "TabbedPane.selectedBackground", "#FFFFFF"));
        FlatLightLaf.setup();
        UIManager.put("Panel.background", FUNDO);
        UIManager.put("Table.rowHeight", 28);
        UIManager.put("OptionPane.yesButtonText", "Sim");
        UIManager.put("OptionPane.noButtonText", "Não");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
        UIManager.put("OptionPane.okButtonText", "OK");
        UIManager.put("FileChooser.cancelButtonText", "Cancelar");
        UIManager.put("FileChooser.openButtonText", "Abrir");
        UIManager.put("FileChooser.saveButtonText", "Salvar");
    }

    public static Font titulo(float tamanho) {
        return UIManager.getFont("Label.font").deriveFont(Font.BOLD, tamanho);
    }
}
