package br.edu.prj.eventos.view;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.view.components.CabecalhoPanel;
import br.edu.prj.eventos.view.components.Componentes;
import br.edu.prj.eventos.view.dialogs.MinhaContaDialog;
import br.edu.prj.eventos.view.dialogs.SobreDialog;
import br.edu.prj.eventos.view.panels.EventosCompartilhadosPanel;
import br.edu.prj.eventos.view.panels.MeusEventosPanel;
import br.edu.prj.eventos.view.panels.UsuariosPanel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.WindowConstants;

/**
 * Janela principal. Exibe somente as abas compatíveis com o perfil autenticado — a verificação
 * efetiva de permissão, porém, ocorre nos services.
 */
public final class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient AppContext ctx;
    private final transient Navegador navegador;
    private transient Usuario usuario;
    private final CabecalhoPanel cabecalho;

    public MainFrame(AppContext ctx, Navegador navegador, Usuario usuario) {
        super(ctx.config().nomeAplicacao());
        this.ctx = ctx;
        this.navegador = navegador;
        this.usuario = usuario;
        setName("main.janela");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setIconImages(Icones.iconesJanela());
        cabecalho = new CabecalhoPanel(ctx.config().nomeAplicacao(), descricaoUsuario(), Icones.logo(40));
        montar();
        setMinimumSize(new Dimension(900, 600));
        setSize(1100, 700);
        setLocationRelativeTo(null);
    }

    private void montar() {
        JButton sair = Componentes.botao("main.sair", "Sair", "sair", e -> sair());
        JButton conta = Componentes.botao("main.conta", "Minha conta", "conta", e -> abrirMinhaConta());
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acoes.setOpaque(false);
        acoes.add(conta);
        acoes.add(sair);
        cabecalho.add(acoes, BorderLayout.EAST);

        JTabbedPane abas = new JTabbedPane();
        abas.setName("main.abas");
        abas.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        switch (usuario.perfil()) {
            case ADMINISTRADOR -> abas.addTab("Usuários", Icones.get("usuarios"), new UsuariosPanel(ctx));
            case AUTOR -> abas.addTab("Meus eventos", Icones.get("evento"), new MeusEventosPanel(ctx));
            case VISUALIZADOR -> abas.addTab("Eventos compartilhados", Icones.get("compartilhar"),
                    new EventosCompartilhadosPanel(ctx));
        }

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(cabecalho, BorderLayout.NORTH);
        raiz.add(abas, BorderLayout.CENTER);
        JPanel rodape = Componentes.linha(FlowLayout.LEFT);
        rodape.setBackground(new Color(0xE2E8F0));
        rodape.setOpaque(true);
        rodape.add(Componentes.rotulo("Banco de dados: " + ctx.config().arquivoBanco()));
        raiz.add(rodape, BorderLayout.SOUTH);
        setContentPane(raiz);
        setJMenuBar(criarMenu());
    }

    private JMenuBar criarMenu() {
        JMenuBar barra = new JMenuBar();
        JMenu menuConta = new JMenu("Conta");
        menuConta.add(item("menu.minhaConta", "Minha conta", "conta", this::abrirMinhaConta));
        menuConta.addSeparator();
        menuConta.add(item("menu.sair", "Sair (trocar de usuário)", "sair", this::sair));
        barra.add(menuConta);

        if (usuario.temPerfil(Perfil.AUTOR)) {
            JMenu dados = new JMenu("Dados");
            dados.add(item("menu.exportar", "Exportar / importar eventos...", "exportar",
                    () -> new br.edu.prj.eventos.view.dialogs.ExportacaoDialog(this, ctx).setVisible(true)));
            barra.add(dados);
        }

        JMenu ajuda = new JMenu("Ajuda");
        ajuda.add(item("menu.sobre", "Sobre", "info", () -> new SobreDialog(this, ctx.config()).setVisible(true)));
        barra.add(ajuda);
        return barra;
    }

    private static JMenuItem item(String nome, String texto, String icone, Runnable acao) {
        JMenuItem i = new JMenuItem(texto, Icones.get(icone));
        i.setName(nome);
        i.addActionListener(e -> acao.run());
        return i;
    }

    private void abrirMinhaConta() {
        new MinhaContaDialog(this, ctx, usuario).setVisible(true);
        ctx.sessao().usuarioAtual().ifPresent(u -> {
            usuario = u;
            cabecalho.setSubtitulo(descricaoUsuario());
        });
    }

    private void sair() {
        if (Dialogos.confirmar(this, "Deseja encerrar a sessão de " + usuario.nome() + "?")) {
            navegador.sair();
        }
    }

    private String descricaoUsuario() {
        return usuario.nome() + "  •  " + usuario.perfil().getDescricao() + "  (" + usuario.login() + ")";
    }
}
