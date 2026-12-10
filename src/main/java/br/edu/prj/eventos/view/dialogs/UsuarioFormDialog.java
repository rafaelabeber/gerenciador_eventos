package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.controller.UsuarioController;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.components.Componentes;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Tela "Cadastro de usuário": inclusão e edição (a senha é definida só na inclusão). */
public final class UsuarioFormDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    private final transient UsuarioController controller;
    private final transient Usuario existente;
    private final JTextField nome = Componentes.texto("usuarioForm.nome", 24, "Nome completo");
    private final JTextField login = Componentes.texto("usuarioForm.login", 16, "letras, números . _ -");
    private final JComboBox<Perfil> perfil = new JComboBox<>(Perfil.values());
    private final JPasswordField senha = new JPasswordField(16);
    private final JPasswordField confirmacao = new JPasswordField(16);
    private boolean salvo;

    public UsuarioFormDialog(Component pai, UsuarioController controller, Usuario existente) {
        super(pai, existente == null ? "Novo usuário" : "Editar usuário", "usuarioForm");
        this.controller = controller;
        this.existente = existente;
        perfil.setName("usuarioForm.perfil");
        senha.setName("usuarioForm.senha");
        confirmacao.setName("usuarioForm.confirmacao");

        Formulario f = new Formulario().campo("Nome*", nome).campo("Login*", login).campo("Perfil*", perfil);
        if (existente == null) {
            f.campo("Senha*", senha).campo("Confirmar senha*", confirmacao);
            senha.setToolTipText("Mínimo de 8 caracteres, com letras e números");
        } else {
            nome.setText(existente.nome());
            login.setText(existente.login());
            perfil.setSelectedItem(existente.perfil());
        }
        JPanel botoes = Componentes.linha(FlowLayout.RIGHT);
        botoes.add(Componentes.botao("usuarioForm.cancelar", "Cancelar", "cancelar", e -> dispose()));
        var salvar = Componentes.botaoPrimario("usuarioForm.salvar", "Salvar", "salvar", e -> salvar());
        botoes.add(salvar);
        getRootPane().setDefaultButton(salvar);
        add(f, BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);
        finalizarLayout();
    }

    /** Exibe o diálogo; retorna {@code true} se salvou. */
    public boolean abrir() {
        setVisible(true);
        return salvo;
    }

    private void salvar() {
        Resultado<Usuario> r = controller.salvar(existente == null ? null : existente.id(), nome.getText(),
                login.getText(), (Perfil) perfil.getSelectedItem(), senha.getPassword(), confirmacao.getPassword());
        if (Dialogos.tratar(this, r, true)) {
            salvo = true;
            dispose();
        }
    }
}
