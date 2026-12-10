package br.edu.prj.eventos.config;

import br.edu.prj.eventos.domain.ArquivoMidia;
import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.EventoDados;
import br.edu.prj.eventos.domain.Midia;
import br.edu.prj.eventos.domain.Perfil;
import br.edu.prj.eventos.domain.Usuario;
import br.edu.prj.eventos.repository.CompartilhamentoRepository;
import br.edu.prj.eventos.repository.EventoRepository;
import br.edu.prj.eventos.repository.MidiaRepository;
import br.edu.prj.eventos.repository.TransactionManager;
import br.edu.prj.eventos.repository.UsuarioRepository;
import br.edu.prj.eventos.service.midia.MidiaProcessada;
import br.edu.prj.eventos.service.midia.ProcessadorMidia;
import br.edu.prj.eventos.service.security.PasswordHasher;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Popula um banco vazio com contas de teste dos três perfis, eventos, mídias (imagens geradas e
 * um vídeo curto embutido) e compartilhamentos — suficiente para o roteiro de verificação.
 * <p>As senhas abaixo são <b>credenciais fictícias de demonstração</b>, documentadas no README.</p>
 */
public final class DadosIniciais {

    private static final Logger LOG = LoggerFactory.getLogger(DadosIniciais.class);

    public static final String SENHA_ADMIN_DEMO = "Admin@123";
    public static final String SENHA_AUTOR_DEMO = "Autor@123";
    public static final String SENHA_VISUALIZADOR_DEMO = "Visual@123";

    private final UsuarioRepository usuarios;
    private final EventoRepository eventos;
    private final MidiaRepository midias;
    private final CompartilhamentoRepository compartilhamentos;
    private final PasswordHasher hasher;
    private final ProcessadorMidia processador;
    private final TransactionManager tx;

    public DadosIniciais(UsuarioRepository usuarios, EventoRepository eventos, MidiaRepository midias,
                         CompartilhamentoRepository compartilhamentos, PasswordHasher hasher,
                         ProcessadorMidia processador, TransactionManager tx) {
        this.usuarios = usuarios;
        this.eventos = eventos;
        this.midias = midias;
        this.compartilhamentos = compartilhamentos;
        this.hasher = hasher;
        this.processador = processador;
        this.tx = tx;
    }

    /**
     * Executa somente quando não há nenhum usuário. Com {@code demo=false}, cria apenas o
     * administrador inicial (necessário para o primeiro acesso).
     */
    public void carregarSeVazio(boolean demo) {
        if (usuarios.contar() > 0) {
            return;
        }
        tx.emTransacao(() -> {
            usuario("Administrador do Sistema", "admin", SENHA_ADMIN_DEMO, Perfil.ADMINISTRADOR);
            if (demo) {
                carregarDemonstracao();
            }
        });
        LOG.info("Banco inicializado {}", demo ? "com dados de demonstração" : "apenas com o administrador");
    }

    private void carregarDemonstracao() {
        Usuario ana = usuario("Ana Autora", "autor", SENHA_AUTOR_DEMO, Perfil.AUTOR);
        Usuario bruno = usuario("Bruno Autor", "autor2", SENHA_AUTOR_DEMO, Perfil.AUTOR);
        Usuario carla = usuario("Carla Visualizadora", "visualizador", SENHA_VISUALIZADOR_DEMO, Perfil.VISUALIZADOR);
        Usuario diego = usuario("Diego Visualizador", "visualizador2", SENHA_VISUALIZADOR_DEMO, Perfil.VISUALIZADOR);
        usuarios.salvar(usuario("Eva Inativa", "inativo", SENHA_VISUALIZADOR_DEMO, Perfil.VISUALIZADOR)
                .comAtivo(false));

        Evento viagem = evento(ana, "Viagem à praia", LocalDate.of(2026, 1, 15), "Florianópolis - SC",
                "Viagem de férias com a família. Fotos do pôr do sol e vídeo da chegada.");
        imagem(viagem, "por-do-sol.png", "Pôr do sol", new Color(249, 115, 22), new Color(147, 51, 234));
        imagem(viagem, "mar.png", "Mar azul", new Color(14, 165, 233), new Color(13, 148, 136));
        video(viagem);
        compartilhamentos.inserir(viagem.id(), carla.id());

        Evento formatura = evento(ana, "Formatura do curso", LocalDate.of(2026, 12, 18), "Auditório Central",
                "Colação de grau da turma de Sistemas de Informação.");
        imagem(formatura, "beca.png", "Formatura", new Color(79, 70, 229), new Color(236, 72, 153));
        compartilhamentos.inserir(formatura.id(), carla.id());
        compartilhamentos.inserir(formatura.id(), diego.id());

        evento(ana, "Reunião de planejamento", LocalDate.of(2026, 11, 5), "Sala 12",
                "Evento privado (não compartilhado).");

        Evento corrida = evento(bruno, "Corrida de rua 10 km", LocalDate.of(2026, 9, 20), "Parque da Cidade",
                "Competição anual.");
        imagem(corrida, "largada.png", "Largada", new Color(22, 163, 74), new Color(234, 179, 8));
        compartilhamentos.inserir(corrida.id(), diego.id());
    }

    private Usuario usuario(String nome, String login, String senha, Perfil perfil) {
        return usuarios.salvar(Usuario.novo(nome, login, hasher.gerarHash(senha.toCharArray()), perfil));
    }

    private Evento evento(Usuario autor, String nome, LocalDate data, String local, String descricao) {
        return eventos.salvar(Evento.novo(new EventoDados(nome, data, local, descricao), autor.id()));
    }

    private void imagem(Evento evento, String arquivo, String titulo, Color c1, Color c2) {
        gravar(evento, new ArquivoMidia(arquivo, gerarImagem(titulo, c1, c2)));
    }

    private void video(Evento evento) {
        try (InputStream in = DadosIniciais.class.getResourceAsStream("/demo/video-demo.mp4")) {
            if (in == null) {
                LOG.warn("Vídeo de demonstração não encontrado nos recursos");
                return;
            }
            gravar(evento, new ArquivoMidia("chegada.mp4", in.readAllBytes()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void gravar(Evento evento, ArquivoMidia arquivo) {
        MidiaProcessada p = processador.processar(arquivo);
        midias.inserir(new Midia(null, evento.id(), p.formato().tipo(), p.nomeArquivo(), p.formato().mimeType(),
                p.conteudo().length, null), p.conteudo(), p.miniatura());
    }

    static byte[] gerarImagem(String titulo, Color c1, Color c2) {
        int w = 960;
        int h = 600;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
            g.fillRect(0, 0, w, h);
            g.setColor(new Color(255, 255, 255, 70));
            g.setStroke(new BasicStroke(6));
            for (int i = 0; i < 7; i++) {
                g.drawOval(80 + i * 120, 330 - i * 30, 140, 140);
            }
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 64));
            g.drawString(titulo, 60, 120);
        } finally {
            g.dispose();
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
