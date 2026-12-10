package br.edu.prj.eventos.view.panels;

import br.edu.prj.eventos.view.components.Componentes;

import java.awt.FlowLayout;
import javax.swing.JFormattedTextField;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Campos de filtro de eventos: nome, intervalo de datas, local e (opcionalmente) autor. */
final class FiltroEventosPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    final JTextField nome = Componentes.texto("filtro.nome", 12, "Nome");
    final JFormattedTextField dataDe;
    final JFormattedTextField dataAte;
    final JTextField local = Componentes.texto("filtro.local", 10, "Local");
    final JTextField autor;

    FiltroEventosPanel(boolean comAutor, Runnable buscar) {
        super(new FlowLayout(FlowLayout.LEFT, 8, 4));
        setOpaque(false);
        dataDe = Componentes.data("filtro.dataDe");
        dataAte = Componentes.data("filtro.dataAte");
        autor = comAutor ? Componentes.texto("filtro.autor", 10, "Autor") : null;
        add(Componentes.rotulo("Filtrar:"));
        add(nome);
        add(Componentes.rotulo("de"));
        add(dataDe);
        add(Componentes.rotulo("até"));
        add(dataAte);
        add(local);
        if (autor != null) {
            add(autor);
            autor.addActionListener(e -> buscar.run());
        }
        add(Componentes.botao("filtro.buscar", "Buscar", "buscar", e -> buscar.run()));
        add(Componentes.botao("filtro.limpar", "Limpar", "limpar", e -> {
            limpar();
            buscar.run();
        }));
        nome.addActionListener(e -> buscar.run());
        local.addActionListener(e -> buscar.run());
    }

    void limpar() {
        nome.setText("");
        dataDe.setValue(null);
        dataDe.setText("");
        dataAte.setValue(null);
        dataAte.setText("");
        local.setText("");
        if (autor != null) {
            autor.setText("");
        }
    }

    String autorTexto() {
        return autor == null ? null : autor.getText();
    }
}
