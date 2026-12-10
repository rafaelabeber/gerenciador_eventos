package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.controller.Datas;
import br.edu.prj.eventos.controller.MidiaController;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.view.components.GaleriaMidiasPanel;

import java.awt.BorderLayout;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.JLabel;

/** Tela "Mídias do evento": associação, consulta e exclusão de imagens e vídeos. */
public final class MidiasDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    public MidiasDialog(Component pai, MidiaController controller, Evento evento, boolean editavel) {
        super(pai, "Mídias — " + evento.nome(), "midias");
        JLabel titulo = new JLabel(evento.nome() + "  •  " + Datas.formatar(evento.data()) + "  •  " + evento.local());
        titulo.setBorder(BorderFactory.createEmptyBorder(10, 12, 4, 12));
        titulo.setFont(br.edu.prj.eventos.view.Tema.titulo(15f));
        GaleriaMidiasPanel galeria = new GaleriaMidiasPanel(controller, evento.id(), editavel);
        galeria.setBorder(BorderFactory.createEmptyBorder(4, 10, 10, 10));
        add(titulo, BorderLayout.NORTH);
        add(galeria, BorderLayout.CENTER);
        finalizarLayout();
    }
}
