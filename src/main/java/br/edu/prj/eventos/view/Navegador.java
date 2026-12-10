package br.edu.prj.eventos.view;

import br.edu.prj.eventos.config.AppContext;
import br.edu.prj.eventos.domain.Usuario;

import javax.swing.JFrame;

/** Controla a troca entre a tela de login e a janela principal (alternância de sessões). */
public final class Navegador {

    private final AppContext ctx;
    private JFrame atual;

    public Navegador(AppContext ctx) {
        this.ctx = ctx;
    }

    public void mostrarLogin() {
        trocar(new LoginFrame(ctx, this));
    }

    public void mostrarPrincipal(Usuario usuario) {
        trocar(new MainFrame(ctx, this, usuario));
    }

    public void sair() {
        ctx.autenticacao().sair();
        mostrarLogin();
    }

    public JFrame janelaAtual() {
        return atual;
    }

    private void trocar(JFrame nova) {
        if (atual != null) {
            atual.dispose();
        }
        atual = nova;
        nova.setVisible(true);
    }
}
