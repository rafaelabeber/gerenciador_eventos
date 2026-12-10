package br.edu.prj.eventos.view.components;

import br.edu.prj.eventos.controller.Datas;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;

/** Criação de tabelas ordenáveis (clique no cabeçalho) com renderização de datas no padrão brasileiro. */
public final class Tabelas {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Tabelas() {
    }

    public static <T> JTable criar(String nome, ModeloTabela<T> modelo) {
        JTable t = new JTable(modelo);
        t.setName(nome);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(false);
        t.setRowSorter(new TableRowSorter<>(modelo));
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
        t.setDefaultRenderer(LocalDate.class, new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void setValue(Object value) {
                super.setValue(value instanceof LocalDate d ? Datas.formatar(d) : value);
            }
        });
        t.setDefaultRenderer(LocalDateTime.class, new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void setValue(Object value) {
                super.setValue(value instanceof LocalDateTime d ? DATA_HORA.format(d) : value);
            }
        });
        return t;
    }

    /** Linha selecionada (convertendo índice da visão para o modelo, por causa da ordenação). */
    public static <T> Optional<T> selecionado(JTable tabela, ModeloTabela<T> modelo) {
        int v = tabela.getSelectedRow();
        return v < 0 ? Optional.empty() : Optional.of(modelo.linha(tabela.convertRowIndexToModel(v)));
    }

    public static void aoClicarDuasVezes(JTable tabela, Runnable acao) {
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tabela.getSelectedRow() >= 0) {
                    acao.run();
                }
            }
        });
    }
}
