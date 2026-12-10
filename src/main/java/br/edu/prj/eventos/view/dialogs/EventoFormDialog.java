package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.controller.Datas;
import br.edu.prj.eventos.controller.EventoController;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.components.Componentes;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.Optional;
import javax.swing.JFormattedTextField;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Tela "Cadastro de evento": inclusão e edição dos dados do evento. */
public final class EventoFormDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    private final transient EventoController controller;
    private final transient Evento existente;
    private final JTextField nome = Componentes.texto("eventoForm.nome", 28, "Ex.: Viagem à praia");
    private final JFormattedTextField data = Componentes.data("eventoForm.data");
    private final JTextField local = Componentes.texto("eventoForm.local", 28, "Ex.: Florianópolis - SC");
    private final JTextArea descricao = new JTextArea(6, 28);
    private transient Evento salvo;

    public EventoFormDialog(Component pai, EventoController controller, Evento existente) {
        super(pai, existente == null ? "Novo evento" : "Editar evento", "eventoForm");
        this.controller = controller;
        this.existente = existente;
        descricao.setName("eventoForm.descricao");
        descricao.setLineWrap(true);
        descricao.setWrapStyleWord(true);
        if (existente != null) {
            nome.setText(existente.nome());
            data.setText(Datas.formatar(existente.data()));
            local.setText(existente.local());
            descricao.setText(existente.descricao() == null ? "" : existente.descricao());
        }
        Formulario f = new Formulario()
                .campo("Nome*", nome)
                .campo("Data* (dd/mm/aaaa)", data)
                .campo("Local*", local)
                .campo("Descrição", new JScrollPane(descricao));
        JPanel botoes = Componentes.linha(FlowLayout.RIGHT);
        botoes.add(Componentes.botao("eventoForm.cancelar", "Cancelar", "cancelar", e -> dispose()));
        botoes.add(Componentes.botaoPrimario("eventoForm.salvar", "Salvar", "salvar", e -> salvar()));
        add(f, BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);
        finalizarLayout();
    }

    /** Exibe o diálogo e retorna o evento salvo (vazio se cancelado). */
    public Optional<Evento> abrir() {
        setVisible(true);
        return Optional.ofNullable(salvo);
    }

    private void salvar() {
        Resultado<Evento> r = controller.salvar(existente == null ? null : existente.id(), nome.getText(),
                data.getText(), local.getText(), descricao.getText());
        if (Dialogos.tratar(this, r, false)) {
            salvo = r.valor();
            dispose();
        }
    }
}
