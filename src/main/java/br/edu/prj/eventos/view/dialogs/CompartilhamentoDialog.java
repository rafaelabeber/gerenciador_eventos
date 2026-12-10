package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.controller.CompartilhamentoController;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.domain.Compartilhamento;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.components.Componentes;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Tela "Compartilhamento": concessão e revogação do acesso de visualizadores. */
public final class CompartilhamentoDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    private final transient CompartilhamentoController controller;
    private final transient Evento evento;
    private final DefaultListModel<Usuario> disponiveis = new DefaultListModel<>();
    private final DefaultListModel<Compartilhamento> autorizados = new DefaultListModel<>();
    private final JList<Usuario> listaDisponiveis = new JList<>(disponiveis);
    private final JList<Compartilhamento> listaAutorizados = new JList<>(autorizados);

    public CompartilhamentoDialog(Component pai, CompartilhamentoController controller, Evento evento) {
        super(pai, "Compartilhamento — " + evento.nome(), "compartilhamento");
        this.controller = controller;
        this.evento = evento;
        listaDisponiveis.setName("compartilhamento.disponiveis");
        listaAutorizados.setName("compartilhamento.autorizados");
        listaDisponiveis.setCellRenderer(renderer());
        listaAutorizados.setCellRenderer(renderer());

        JPanel colunas = new JPanel(new GridLayout(1, 2, 12, 0));
        colunas.setBorder(BorderFactory.createEmptyBorder(10, 12, 4, 12));
        colunas.add(coluna("Visualizadores disponíveis", listaDisponiveis,
                Componentes.botaoPrimario("compartilhamento.conceder", "Conceder acesso", "compartilhar",
                        e -> conceder())));
        colunas.add(coluna("Pessoas autorizadas", listaAutorizados,
                Componentes.botao("compartilhamento.revogar", "Revogar acesso", "revogar", e -> revogar())));

        JLabel dica = Componentes.rotulo("Selecione um ou mais visualizadores (Ctrl+clique). "
                + "Eventos sem compartilhamento são privados.");
        dica.setBorder(BorderFactory.createEmptyBorder(4, 14, 10, 14));
        add(colunas, BorderLayout.CENTER);
        add(dica, BorderLayout.SOUTH);
        carregar();
        finalizarLayout();
    }

    private static JPanel coluna(String titulo, JList<?> lista, Component botao) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        JScrollPane sp = new JScrollPane(lista);
        sp.setPreferredSize(new Dimension(300, 260));
        p.add(new JLabel(titulo), BorderLayout.NORTH);
        p.add(sp, BorderLayout.CENTER);
        p.add(botao, BorderLayout.SOUTH);
        return p;
    }

    private void carregar() {
        disponiveis.clear();
        autorizados.clear();
        Resultado<List<Usuario>> d = controller.disponiveis(evento.id());
        Resultado<List<Compartilhamento>> a = controller.autorizados(evento.id());
        if (Dialogos.tratar(this, d, false) && Dialogos.tratar(this, a, false)) {
            d.valor().forEach(disponiveis::addElement);
            a.valor().forEach(autorizados::addElement);
        }
    }

    private void conceder() {
        List<Usuario> selecionados = listaDisponiveis.getSelectedValuesList();
        if (selecionados.isEmpty()) {
            Dialogos.erro(this, "Selecione ao menos um visualizador.");
            return;
        }
        for (Usuario u : selecionados) {
            Dialogos.tratar(this, controller.compartilhar(evento.id(), u.id()), false);
        }
        carregar();
    }

    private void revogar() {
        Compartilhamento c = listaAutorizados.getSelectedValue();
        if (c == null) {
            Dialogos.erro(this, "Selecione uma pessoa autorizada.");
            return;
        }
        if (Dialogos.confirmar(this, "Revogar o acesso de " + c.visualizadorNome() + " ao evento?")) {
            Dialogos.tratar(this, controller.revogar(evento.id(), c.visualizadorId()), false);
            carregar();
        }
    }

    private static DefaultListCellRenderer renderer() {
        return new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean sel, boolean foco) {
                Object texto = value;
                if (value instanceof Usuario u) {
                    texto = u.nome() + " (" + u.login() + ")";
                } else if (value instanceof Compartilhamento c) {
                    texto = c.visualizadorNome() + " (" + c.visualizadorLogin() + ")";
                }
                JLabel l = (JLabel) super.getListCellRendererComponent(list, texto, index, sel, foco);
                l.setIcon(br.edu.prj.eventos.view.Icones.get("usuario"));
                return l;
            }
        };
    }
}
