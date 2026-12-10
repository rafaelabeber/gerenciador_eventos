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
import br.edu.prj.eventos.view.dialogs.CompartilhamentoDialog;
import br.edu.prj.eventos.view.dialogs.EventoDetalhesDialog;
import br.edu.prj.eventos.view.dialogs.EventoFormDialog;
import br.edu.prj.eventos.view.dialogs.MidiasDialog;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

/** Tela "Meus eventos": consulta e gerenciamento dos eventos do autor. */
public final class MeusEventosPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient AppContext ctx;
    private final transient EventoController controller;
    private final FiltroEventosPanel filtro;
    private final ModeloTabela<Evento> modelo = new ModeloTabela<>(
            new Coluna<>("Nome", String.class, Evento::nome),
            new Coluna<>("Data", LocalDate.class, Evento::data),
            new Coluna<>("Local", String.class, Evento::local),
            new Coluna<>("Descrição", String.class, e -> e.descricao() == null ? "" : e.descricao()));
    private final JTable tabela = Tabelas.criar("eventos.tabela", modelo);

    public MeusEventosPanel(AppContext ctx) {
        super(new BorderLayout(0, 8));
        this.ctx = ctx;
        this.controller = ctx.eventos();
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        filtro = new FiltroEventosPanel(false, this::carregar);

        JPanel acoes = Componentes.linha(FlowLayout.LEFT);
        acoes.add(Componentes.botaoPrimario("eventos.novo", "Novo evento", "adicionar", e -> novo()));
        acoes.add(Componentes.botao("eventos.editar", "Editar", "editar", e -> editar()));
        acoes.add(Componentes.botao("eventos.detalhes", "Detalhes", "visualizar", e -> detalhes()));
        acoes.add(Componentes.botao("eventos.midias", "Mídias", "midias", e -> midias()));
        acoes.add(Componentes.botao("eventos.compartilhar", "Compartilhamento", "compartilhar", e -> compartilhar()));
        acoes.add(Componentes.botao("eventos.excluir", "Excluir", "excluir", e -> excluir()));

        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(filtro, BorderLayout.NORTH);
        topo.add(acoes, BorderLayout.SOUTH);
        add(topo, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        Tabelas.aoClicarDuasVezes(tabela, this::detalhes);
        carregar();
    }

    public void carregar() {
        Resultado<List<Evento>> r = controller.listarMeus(filtro.nome.getText(), filtro.dataDe.getText(),
                filtro.dataAte.getText(), filtro.local.getText());
        if (Dialogos.tratar(this, r, false)) {
            modelo.setLinhas(r.valor());
        }
    }

    private Optional<Evento> selecionado() {
        Optional<Evento> e = Tabelas.selecionado(tabela, modelo);
        if (e.isEmpty()) {
            Dialogos.erro(this, "Selecione um evento na lista.");
        }
        return e;
    }

    private void novo() {
        new EventoFormDialog(this, controller, null).abrir().ifPresent(criado -> {
            carregar();
            if (Dialogos.confirmar(this, "Evento cadastrado. Deseja adicionar imagens ou vídeos agora?")) {
                new MidiasDialog(this, ctx.midias(), criado, true).setVisible(true);
            }
        });
    }

    private void editar() {
        selecionado().ifPresent(e -> new EventoFormDialog(this, controller, e).abrir().ifPresent(x -> carregar()));
    }

    private void detalhes() {
        selecionado().ifPresent(e -> new EventoDetalhesDialog(this, ctx, e.id()).setVisible(true));
    }

    private void midias() {
        selecionado().ifPresent(e -> new MidiasDialog(this, ctx.midias(), e, true).setVisible(true));
    }

    private void compartilhar() {
        selecionado().ifPresent(e -> new CompartilhamentoDialog(this, ctx.compartilhamentos(), e).setVisible(true));
    }

    private void excluir() {
        selecionado().ifPresent(e -> {
            if (Dialogos.confirmar(this, "Excluir o evento \"" + e.nome()
                    + "\"?\nSuas mídias e compartilhamentos também serão removidos.")
                    && Dialogos.tratar(this, controller.excluir(e.id()), true)) {
                carregar();
            }
        });
    }
}
