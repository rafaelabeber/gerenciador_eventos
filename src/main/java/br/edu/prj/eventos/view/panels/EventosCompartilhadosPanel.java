package br.edu.prj.eventos.view.panels;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.controller.EventoController;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.components.Componentes;
import br.edu.prj.eventos.view.components.ModeloTabela;
import br.edu.prj.eventos.view.components.ModeloTabela.Coluna;
import br.edu.prj.eventos.view.components.Tabelas;
import br.edu.prj.eventos.view.dialogs.EventoDetalhesDialog;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

/** Tela "Eventos compartilhados": consulta dos eventos recebidos pelo visualizador. */
public final class EventosCompartilhadosPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient AppContext ctx;
    private final transient EventoController controller;
    private final FiltroEventosPanel filtro;
    private final ModeloTabela<Evento> modelo = new ModeloTabela<>(
            new Coluna<>("Nome", String.class, Evento::nome),
            new Coluna<>("Data", LocalDate.class, Evento::data),
            new Coluna<>("Local", String.class, Evento::local),
            new Coluna<>("Autor", String.class, Evento::autorNome));
    private final JTable tabela = Tabelas.criar("compartilhados.tabela", modelo);

    public EventosCompartilhadosPanel(AppContext ctx) {
        super(new BorderLayout(0, 8));
        this.ctx = ctx;
        this.controller = ctx.eventos();
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        filtro = new FiltroEventosPanel(true, this::carregar);
        JPanel acoes = Componentes.linha(FlowLayout.LEFT);
        acoes.add(Componentes.botaoPrimario("compartilhados.detalhes", "Abrir detalhes", "visualizar", e -> abrir()));
        acoes.add(Componentes.botao("compartilhados.atualizar", "Atualizar", "atualizar", e -> carregar()));
        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(filtro, BorderLayout.NORTH);
        topo.add(acoes, BorderLayout.SOUTH);
        add(topo, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        Tabelas.aoClicarDuasVezes(tabela, this::abrir);
        carregar();
    }

    public void carregar() {
        Resultado<List<Evento>> r = controller.listarCompartilhados(filtro.nome.getText(), filtro.dataDe.getText(),
                filtro.dataAte.getText(), filtro.local.getText(), filtro.autorTexto());
        if (Dialogos.tratar(this, r, false)) {
            modelo.setLinhas(r.valor());
        }
    }

    private void abrir() {
        Tabelas.selecionado(tabela, modelo).ifPresentOrElse(
                e -> new EventoDetalhesDialog(this, ctx, e.id()).setVisible(true),
                () -> Dialogos.erro(this, "Selecione um evento na lista."));
        carregar(); // reflete eventuais revogações
    }
}
