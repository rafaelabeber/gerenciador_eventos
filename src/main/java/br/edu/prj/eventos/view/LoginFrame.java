package br.edu.prj.eventos.view;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.view.components.CabecalhoPanel;
import br.edu.prj.eventos.view.components.Componentes;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

/** Tela de login (identificação e autenticação). */
public final class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient AppContext ctx;
    private final transient Navegador navegador;
    private final JTextField campoLogin = Componentes.texto("login.usuario", 20, "seu login");
    private final JPasswordField campoSenha = new JPasswordField(20);
    private final JLabel mensagem = new JLabel(" ");

    public LoginFrame(AppContext ctx, Navegador navegador) {
        super(ctx.config().nomeAplicacao() + " — Login");
        this.ctx = ctx;
        this.navegador = navegador;
        setName("login.janela");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setIconImages(Icones.iconesJanela());
        montar();
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void montar() {
        campoSenha.setName("login.senha");
        campoSenha.putClientProperty("JTextField.placeholderText", "sua senha");
        campoSenha.putClientProperty("JPasswordField.showRevealButton", true);
        mensagem.setName("login.mensagem");
        mensagem.setForeground(Tema.ERRO);

        JButton entrar = Componentes.botaoPrimario("login.entrar", "Entrar", "entrar", e -> entrar());
        getRootPane().setDefaultButton(entrar);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Login", Icones.get("usuario"), JLabel.LEFT), c);
        c.gridy++;
        form.add(campoLogin, c);
        c.gridy++;
        form.add(new JLabel("Senha", Icones.get("cadeado"), JLabel.LEFT), c);
        c.gridy++;
        form.add(campoSenha, c);
        c.gridy++;
        form.add(mensagem, c);
        c.gridy++;
        c.insets = new Insets(10, 4, 4, 4);
        form.add(entrar, c);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(new CabecalhoPanel(ctx.config().nomeAplicacao(), "Identifique-se para continuar", Icones.logo(48)),
                BorderLayout.NORTH);
        raiz.add(form, BorderLayout.CENTER);
        setContentPane(raiz);
    }

    private void entrar() {
        Resultado<Usuario> r = ctx.autenticacao().entrar(campoLogin.getText(), campoSenha.getPassword());
        campoSenha.setText("");
        if (r.falhou()) {
            mensagem.setText(r.mensagem().orElse("Falha no login."));
            campoSenha.requestFocusInWindow();
            return;
        }
        navegador.mostrarPrincipal(r.valor());
    }
}
