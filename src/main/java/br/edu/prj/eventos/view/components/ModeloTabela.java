package br.edu.prj.eventos.view.components;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.table.AbstractTableModel;

/** Modelo de tabela genérico, definido por colunas (título, tipo, extrator). */
public final class ModeloTabela<T> extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private final List<Coluna<T>> colunas;
    private final List<T> linhas = new ArrayList<>();

    @SafeVarargs
    public ModeloTabela(Coluna<T>... colunas) {
        this.colunas = List.of(colunas);
    }

    public void setLinhas(List<T> novas) {
        linhas.clear();
        linhas.addAll(novas);
        fireTableDataChanged();
    }

    public T linha(int indiceModelo) {
        return linhas.get(indiceModelo);
    }

    @Override
    public int getRowCount() {
        return linhas.size();
    }

    @Override
    public int getColumnCount() {
        return colunas.size();
    }

    @Override
    public String getColumnName(int c) {
        return colunas.get(c).titulo();
    }

    @Override
    public Class<?> getColumnClass(int c) {
        return colunas.get(c).tipo();
    }

    @Override
    public Object getValueAt(int l, int c) {
        return colunas.get(c).extrator().apply(linhas.get(l));
    }

    /** Definição de coluna. */
    public record Coluna<T>(String titulo, Class<?> tipo, Function<T, ?> extrator) {
    }
}
