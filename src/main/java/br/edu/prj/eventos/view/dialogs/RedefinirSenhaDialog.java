package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.controller.UsuarioController;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.components.Componentes;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

/** Redefinição de senha de um usuário pelo administrador. */
public final class RedefinirSenhaDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    public RedefinirSenhaDialog(Component pai, UsuarioController controller, Usuario usuario) {
        super(pai, "Redefinir senha", "redefinirSenha");
        JPasswordField nova = new JPasswordField(16);
        JPasswordField conf = new JPasswordField(16);
        nova.setName("redefinirSenha.nova");
        conf.setName("redefinirSenha.confirmacao");
        Formulario f = new Formulario()
                .campo("Usuário", new JLabel(usuario.nome() + " (" + usuario.login() + ")"))
                .campo("Nova senha*", nova)
                .campo("Confirmar*", conf);
        JPanel botoes = Componentes.linha(FlowLayout.RIGHT);
        botoes.add(Componentes.botao("redefinirSenha.cancelar", "Cancelar", "cancelar", e -> dispose()));
        botoes.add(Componentes.botaoPrimario("redefinirSenha.salvar", "Redefinir", "chave", e -> {
            if (Dialogos.confirmar(this, "Confirma a redefinição da senha de " + usuario.nome() + "?")
                    && Dialogos.tratar(this, controller.redefinirSenha(usuario.id(), nova.getPassword(),
                    conf.getPassword()), true)) {
                dispose();
            }
        }));
        add(f, BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);
        finalizarLayout();
    }
}
