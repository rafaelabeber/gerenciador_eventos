package br.edu.prj.eventos.service.midia;

import br.edu.prj.eventos.domain.ArquivoMidia;
import br.edu.prj.eventos.domain.TipoMidia;
import br.edu.prj.eventos.service.exception.ValidacaoException;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Valida mídias (nome, extensão, tamanho, assinatura e — para imagens — decodificação real)
 * e gera miniaturas PNG. Imagens com dimensões excessivas são rejeitadas antes de serem
 * decodificadas, evitando consumo exagerado de memória ("decompression bomb").
 */
public final class ProcessadorMidia {

    public static final int LARGURA_MINIATURA = 160;
    public static final int ALTURA_MINIATURA = 120;
    static final long MAX_PIXELS = 40_000_000L;
    private static final int MAX_NOME_ARQUIVO = 150;

    public MidiaProcessada processar(ArquivoMidia arquivo) {
        if (arquivo == null) {
            throw new ValidacaoException("Nenhum arquivo informado.");
        }
        String nome = sanitizarNome(arquivo.nomeArquivo());
        FormatoMidia formato = FormatoMidia.porExtensao(nome).orElseThrow(() -> new ValidacaoException(
                "Formato de arquivo não suportado: \"" + nome + "\". " + FormatoMidia.descricaoFormatosAceitos()));
        byte[] conteudo = arquivo.conteudo();
        if (conteudo.length == 0) {
            throw new ValidacaoException("O arquivo \"" + nome + "\" está vazio.");
        }
        if (conteudo.length > formato.limiteBytes()) {
            throw new ValidacaoException("O arquivo \"" + nome + "\" excede o limite de "
                    + formato.limiteBytes() / (1024 * 1024) + " MB para " + formato.tipo() + ".");
        }
        if (!formato.assinaturaConfere(conteudo)) {
            throw new ValidacaoException("O conteúdo de \"" + nome + "\" não corresponde a um arquivo "
                    + formato.name() + " válido.");
        }
        byte[] miniatura = formato.tipo() == TipoMidia.IMAGEM ? gerarMiniatura(nome, conteudo) : null;
        return new MidiaProcessada(formato, nome, conteudo, miniatura);
    }

    /**
     * Mantém apenas o nome-base do arquivo (sem diretórios), remove caracteres de controle e
     * separadores de caminho e limita o tamanho — o nome nunca é usado para montar caminhos.
     */
    public static String sanitizarNome(String nomeOriginal) {
        if (nomeOriginal == null || nomeOriginal.isBlank()) {
            throw new ValidacaoException("Nome de arquivo inválido.");
        }
        String nome = nomeOriginal.replace('\\', '/');
        nome = nome.substring(nome.lastIndexOf('/') + 1);
        nome = nome.replaceAll("[\\p{Cntrl}:*?\"<>|]", "_").strip();
        while (nome.startsWith(".")) {
            nome = nome.substring(1);
        }
        if (nome.isBlank()) {
            throw new ValidacaoException("Nome de arquivo inválido.");
        }
        if (nome.length() > MAX_NOME_ARQUIVO) {
            int ponto = nome.lastIndexOf('.');
            String ext = ponto > 0 ? nome.substring(ponto) : "";
            nome = nome.substring(0, MAX_NOME_ARQUIVO - ext.length()) + ext;
        }
        return nome;
    }

    private static byte[] gerarMiniatura(String nome, byte[] conteudo) {
        BufferedImage original = lerImagemSegura(nome, conteudo);
        double escala = Math.min(1.0, Math.min(
                (double) LARGURA_MINIATURA / original.getWidth(),
                (double) ALTURA_MINIATURA / original.getHeight()));
        int w = Math.max(1, (int) Math.round(original.getWidth() * escala));
        int h = Math.max(1, (int) Math.round(original.getHeight() * escala));
        BufferedImage mini = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = mini.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(original, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(mini, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BufferedImage lerImagemSegura(String nome, byte[] conteudo) {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(conteudo))) {
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(iis);
            if (!leitores.hasNext()) {
                throw new ValidacaoException("Não foi possível ler a imagem \"" + nome + "\".");
            }
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(iis, true, true);
                long pixels = (long) leitor.getWidth(0) * leitor.getHeight(0);
                if (pixels <= 0 || pixels > MAX_PIXELS) {
                    throw new ValidacaoException("A imagem \"" + nome + "\" tem dimensões inválidas ou excessivas.");
                }
                BufferedImage img = leitor.read(0);
                if (img == null) {
                    throw new ValidacaoException("Não foi possível ler a imagem \"" + nome + "\".");
                }
                return img;
            } finally {
                leitor.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof ValidacaoException v) {
                throw v;
            }
            throw new ValidacaoException("A imagem \"" + nome + "\" está corrompida ou em formato inválido.", e);
        }
    }
}
