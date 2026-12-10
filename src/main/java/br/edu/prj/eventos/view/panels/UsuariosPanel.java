package br.edu.prj.eventos.view.panels;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.controller.Resultado;
import br.edu.prj.eventos.controller.UsuarioController;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.view.Dialogos;
import br.edu.prj.eventos.view.components.Componentes;
import br.edu.prj.eventos.view.components.ModeloTabela;
import br.edu.prj.eventos.view.components.ModeloTabela.Coluna;
import br.edu.prj.eventos.view.components.Tabelas;
import br.edu.prj.eventos.view.dialogs.RedefinirSenhaDialog;
import br.edu.prj.eventos.view.dialogs.UsuarioFormDialog;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

/** Tela "Usuários": listagem, filtros e operações administrativas. */
public final class UsuariosPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient UsuarioController controller;
    private final JTextField filtroNome = Componentes.texto("usuarios.filtroNome", 14, "Nome");
    private final JTextField filtroLogin = Componentes.texto("usuarios.filtroLogin", 10, "Login");
    private final JComboBox<Object> filtroPerfil = new JComboBox<>();
    private final ModeloTabela<Usuario> modelo = new ModeloTabela<>(
            new Coluna<>("Nome", String.class, Usuario::nome),
            new Coluna<>("Login", String.class, Usuario::login),
            new Coluna<>("Perfil", String.class, u -> u.perfil().getDescricao()),
            new Coluna<>("Situação", String.class, u -> u.ativo() ? "Ativa" : "Desativada"),
            new Coluna<>("Criado em", LocalDateTime.class, Usuario::criadoEm));
    private final JTable tabela = Tabelas.criar("usuarios.tabela", modelo);

    public UsuariosPanel(AppContext ctx) {
        super(new BorderLayout(0, 8));
        this.controller = ctx.usuarios();
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        filtroPerfil.setName("usuarios.filtroPerfil");
        filtroPerfil.addItem("Todos os perfis");
        for (Perfil p : Perfil.values()) {
            filtroPerfil.addItem(p);
        }

        JPanel filtros = Componentes.linha(FlowLayout.LEFT);
        filtros.add(Componentes.rotulo("Filtrar:"));
        filtros.add(filtroNome);
        filtros.add(filtroLogin);
        filtros.add(filtroPerfil);
        filtros.add(Componentes.botao("usuarios.buscar", "Buscar", "buscar", e -> carregar()));
        filtros.add(Componentes.botao("usuarios.limpar", "Limpar", "limpar", e -> limparFiltros()));
        filtroNome.addActionListener(e -> carregar());
        filtroLogin.addActionListener(e -> carregar());

        JPanel acoes = Componentes.linha(FlowLayout.LEFT);
        acoes.add(Componentes.botaoPrimario("usuarios.novo", "Novo usuário", "adicionar", e -> novo()));
        acoes.add(Componentes.botao("usuarios.editar", "Editar", "editar", e -> editar()));
        acoes.add(Componentes.botao("usuarios.ativar", "Ativar/Desativar", "ativar", e -> alternarAtivo()));
        acoes.add(Componentes.botao("usuarios.senha", "Redefinir senha", "chave", e -> redefinirSenha()));
        acoes.add(Componentes.botao("usuarios.excluir", "Excluir", "excluir", e -> excluir()));

        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(filtros, BorderLayout.NORTH);
        topo.add(acoes, BorderLayout.SOUTH);
        add(topo, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        Tabelas.aoClicarDuasVezes(tabela, this::editar);
        carregar();
    }

    private void carregar() {
        Perfil perfil = filtroPerfil.getSelectedItem() instanceof Perfil p ? p : null;
        Resultado<List<Usuario>> r = controller.listar(filtroNome.getText(), filtroLogin.getText(), perfil);
        if (Dialogos.tratar(this, r, false)) {
            modelo.setLinhas(r.valor());
        }
    }

    private void limparFiltros() {
        filtroNome.setText("");
        filtroLogin.setText("");
        filtroPerfil.setSelectedIndex(0);
        carregar();
    }

    private Optional<Usuario> selecionado() {
        Optional<Usuario> u = Tabelas.selecionado(tabela, modelo);
        if (u.isEmpty()) {
            Dialogos.erro(this, "Selecione um usuário na lista.");
        }
        return u;
    }

    private void novo() {
        if (new UsuarioFormDialog(this, controller, null).abrir()) {
            carregar();
        }
    }

    private void editar() {
        selecionado().ifPresent(u -> {
            if (new UsuarioFormDialog(this, controller, u).abrir()) {
                carregar();
            }
        });
    }

    private void alternarAtivo() {
        selecionado().ifPresent(u -> {
            String acao = u.ativo() ? "desativar" : "ativar";
            if (Dialogos.confirmar(this, "Deseja " + acao + " a conta de " + u.nome() + "?")
                    && Dialogos.tratar(this, controller.definirAtivo(u.id(), !u.ativo()), true)) {
                carregar();
            }
        });
    }

    private void redefinirSenha() {
        selecionado().ifPresent(u -> new RedefinirSenhaDialog(this, controller, u).setVisible(true));
    }

    private void excluir() {
        selecionado().ifPresent(u -> {
            if (Dialogos.confirmar(this, "Excluir definitivamente o usuário \"" + u.nome()
                    + "\"?\nEsta operação não pode ser desfeita.")
                    && Dialogos.tratar(this, controller.excluir(u.id()), true)) {
                carregar();
            }
        });
    }
}
