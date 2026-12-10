package br.edu.prj.eventos.view.dialogs;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.controller.ContaController;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.components.Componentes;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

/** Tela "Minha conta": atualização do próprio nome e da própria senha (o perfil não pode ser alterado). */
public final class MinhaContaDialog extends DialogoBase {

    private static final long serialVersionUID = 1L;

    public MinhaContaDialog(Component pai, AppContext ctx, Usuario usuario) {
        super(pai, "Minha conta", "minhaConta");
        ContaController controller = ctx.conta();

        JTextField nome = Componentes.texto("conta.nome", 24, "Nome");
        nome.setText(usuario.nome());
        Formulario dados = new Formulario()
                .campo("Login:", new JLabel(usuario.login()))
                .campo("Perfil:", new JLabel(usuario.perfil().getDescricao() + " (não alterável)"))
                .campo("Nome*", nome);
        JPanel abaDados = new JPanel(new BorderLayout());
        abaDados.add(dados, BorderLayout.CENTER);
        JPanel b1 = Componentes.linha(FlowLayout.RIGHT);
        b1.add(Componentes.botaoPrimario("conta.salvarNome", "Salvar", "salvar",
                e -> Dialogos.tratar(this, controller.atualizarNome(nome.getText()), true)));
        abaDados.add(b1, BorderLayout.SOUTH);

        JPasswordField atual = new JPasswordField(16);
        JPasswordField nova = new JPasswordField(16);
        JPasswordField conf = new JPasswordField(16);
        atual.setName("conta.senhaAtual");
        nova.setName("conta.novaSenha");
        conf.setName("conta.confirmacao");
        Formulario senhas = new Formulario()
                .campo("Senha atual*", atual)
                .campo("Nova senha*", nova)
                .campo("Confirmar*", conf);
        JPanel abaSenha = new JPanel(new BorderLayout());
        abaSenha.add(senhas, BorderLayout.CENTER);
        JPanel b2 = Componentes.linha(FlowLayout.RIGHT);
        b2.add(Componentes.botaoPrimario("conta.salvarSenha", "Alterar senha", "chave", e -> {
            if (Dialogos.tratar(this, controller.alterarSenha(atual.getPassword(), nova.getPassword(),
                    conf.getPassword()), true)) {
                atual.setText("");
                nova.setText("");
                conf.setText("");
            }
        }));
        abaSenha.add(b2, BorderLayout.SOUTH);

        JTabbedPane abas = new JTabbedPane();
        abas.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        abas.addTab("Dados", br.edu.prj.eventos.view.Icones.get("usuario"), abaDados);
        abas.addTab("Senha", br.edu.prj.eventos.view.Icones.get("cadeado"), abaSenha);
        add(abas, BorderLayout.CENTER);
        finalizarLayout();
    }
}
