package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.controller.Datas;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.components.GaleriaMidiasPanel;

import java.awt.BorderLayout;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * Tela "Detalhes do evento": dados completos, imagens e reprodução de vídeos. Os dados são
 * obtidos pelo controller, que valida a autorização (autor ou visualizador autorizado).
 */
public final class EventoDetalhesDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    public EventoDetalhesDialog(Component pai, AppContext ctx, long eventoId) {
        super(pai, "Detalhes do evento", "detalhes");
        Resultado<Evento> r = ctx.eventos().detalhar(eventoId);
        if (r.falhou()) {
            Dialogos.erro(pai, r.mensagem().orElse("Evento indisponível."));
            add(new JLabel("Evento indisponível."));
            finalizarLayout();
            return;
        }
        Evento e = r.valor();
        Formulario dados = new Formulario()
                .campo("Nome:", negrito(e.nome()))
                .campo("Data:", new JLabel(Datas.formatar(e.data())))
                .campo("Local:", new JLabel(e.local()))
                .campo("Autor:", new JLabel(e.autorNome()));
        JTextArea descricao = new JTextArea(e.descricao() == null ? "(sem descrição)" : e.descricao(), 3, 50);
        descricao.setName("detalhes.descricao");
        descricao.setEditable(false);
        descricao.setLineWrap(true);
        descricao.setWrapStyleWord(true);
        dados.campo("Descrição:", new JScrollPane(descricao));

        JPanel topo = new JPanel(new BorderLayout());
        topo.add(dados, BorderLayout.CENTER);
        GaleriaMidiasPanel galeria = new GaleriaMidiasPanel(ctx.midias(), e.id(), false);
        galeria.setBorder(BorderFactory.createEmptyBorder(0, 12, 12, 12));
        add(topo, BorderLayout.NORTH);
        add(galeria, BorderLayout.CENTER);
        finalizarLayout();
    }

    private static JLabel negrito(String texto) {
        JLabel l = new JLabel(texto);
        l.setName("detalhes.nome");
        l.setFont(br.edu.prj.eventos.view.Tema.titulo(14f));
        return l;
    }
}
