package br.edu.prj.eventos.service.io;

import br.edu.prj.eventos.domain.FormatoExportacao;
import br.edu.prj.eventos.service.exception.ImportacaoException;
import br.edu.prj.eventos.service.io.PacoteExportacao.EventoExportado;
import br.edu.prj.eventos.service.io.PacoteExportacao.MidiaExportada;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Formato binário próprio (.gevt), big-endian:
 * <pre>
 * magic "GEVT" | versão (int) | exportadoEm (str) | autorLogin (str) | qtdEventos (int)
 *   evento: idOrigem (long) | nome | data | local | descricao? | qtdMidias (int)
 *     mídia: idOrigem (long) | tipo | nomeArquivo | mimeType | tamanho (int) | bytes
 *   qtdCompartilhamentos (int) | logins (str)...
 * str = tamanho (int, -1 para nulo) + bytes UTF-8
 * </pre>
 * Todos os tamanhos lidos são limitados, evitando alocações gigantes com arquivos corrompidos.
 */
public final class CodecBinario implements CodecExportacao {

    static final byte[] MAGIC = {'G', 'E', 'V', 'T'};
    private static final int MAX_STRING = 64 * 1024;
    private static final int MAX_ITENS = 100_000;
    private static final int MAX_MIDIA = 64 * 1024 * 1024;

    @Override
    public FormatoExportacao formato() {
        return FormatoExportacao.BINARIO;
    }

    @Override
    public void escrever(PacoteExportacao p, OutputStream saida) throws IOException {
        DataOutputStream out = new DataOutputStream(new BufferedOutputStream(saida));
        out.write(MAGIC);
        out.writeInt(p.versao());
        escreverTexto(out, p.exportadoEm());
        escreverTexto(out, p.autorLogin());
        out.writeInt(p.eventos().size());
        for (EventoExportado e : p.eventos()) {
            out.writeLong(e.idOrigem());
            escreverTexto(out, e.nome());
            escreverTexto(out, e.data());
            escreverTexto(out, e.local());
            escreverTexto(out, e.descricao());
            out.writeInt(e.midias().size());
            for (MidiaExportada m : e.midias()) {
                out.writeLong(m.idOrigem());
                escreverTexto(out, m.tipo());
                escreverTexto(out, m.nomeArquivo());
                escreverTexto(out, m.mimeType());
                out.writeInt(m.conteudo().length);
                out.write(m.conteudo());
            }
            out.writeInt(e.compartilhadoCom().size());
            for (String login : e.compartilhadoCom()) {
                escreverTexto(out, login);
            }
        }
        out.flush();
    }

    @Override
    public PacoteExportacao ler(InputStream entrada) throws IOException {
        DataInputStream in = new DataInputStream(new BufferedInputStream(entrada));
        try {
            byte[] magic = new byte[MAGIC.length];
            in.readFully(magic);
            if (!java.util.Arrays.equals(magic, MAGIC)) {
                throw new ImportacaoException("O arquivo não é uma exportação binária do Gerenciador de Eventos.");
            }
            int versao = in.readInt();
            if (versao != PacoteExportacao.VERSAO_ATUAL) {
                throw new ImportacaoException("Versão de arquivo não suportada: " + versao + ".");
            }
            String exportadoEm = lerTexto(in);
            String autor = lerTexto(in);
            int qtdEventos = lerQuantidade(in);
            List<EventoExportado> eventos = new ArrayList<>();
            for (int i = 0; i < qtdEventos; i++) {
                long id = in.readLong();
                String nome = lerTexto(in);
                String data = lerTexto(in);
                String local = lerTexto(in);
                String descricao = lerTexto(in);
                int qtdMidias = lerQuantidade(in);
                List<MidiaExportada> midias = new ArrayList<>();
                for (int j = 0; j < qtdMidias; j++) {
                    long idMidia = in.readLong();
                    String tipo = lerTexto(in);
                    String arquivo = lerTexto(in);
                    String mime = lerTexto(in);
                    int tamanho = in.readInt();
                    if (tamanho < 0 || tamanho > MAX_MIDIA) {
                        throw new ImportacaoException("Tamanho de mídia inválido no arquivo: " + tamanho + ".");
                    }
                    byte[] conteudo = new byte[tamanho];
                    in.readFully(conteudo);
                    midias.add(new MidiaExportada(idMidia, tipo, arquivo, mime, conteudo));
                }
                int qtdComp = lerQuantidade(in);
                List<String> logins = new ArrayList<>();
                for (int k = 0; k < qtdComp; k++) {
                    logins.add(lerTexto(in));
                }
                eventos.add(new EventoExportado(id, nome, data, local, descricao, midias, logins));
            }
            if (in.read() != -1) {
                throw new ImportacaoException("O arquivo contém dados extras após o fim esperado.");
            }
            return new PacoteExportacao(versao, exportadoEm, autor, eventos);
        } catch (EOFException e) {
            throw new ImportacaoException("O arquivo binário está truncado ou corrompido.", e);
        }
    }

    private static void escreverTexto(DataOutputStream out, String s) throws IOException {
        if (s == null) {
            out.writeInt(-1);
            return;
        }
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        out.writeInt(b.length);
        out.write(b);
    }

    private static String lerTexto(DataInputStream in) throws IOException {
        int tamanho = in.readInt();
        if (tamanho == -1) {
            return null;
        }
        if (tamanho < 0 || tamanho > MAX_STRING) {
            throw new ImportacaoException("Campo de texto com tamanho inválido no arquivo: " + tamanho + ".");
        }
        byte[] b = new byte[tamanho];
        in.readFully(b);
        return new String(b, StandardCharsets.UTF_8);
    }

    private static int lerQuantidade(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > MAX_ITENS) {
            throw new ImportacaoException("Quantidade de registros inválida no arquivo: " + n + ".");
        }
        return n;
    }
}
