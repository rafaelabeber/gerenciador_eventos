package br.edu.prj.eventos.service.io;

import java.util.List;

/**
 * Estrutura independente de formato usada na exportação/importação.
 * Os identificadores de origem são preservados apenas como referência; na importação
 * novos identificadores são gerados e os relacionamentos são remapeados.
 */
public record PacoteExportacao(int versao, String exportadoEm, String autorLogin, List<EventoExportado> eventos) {

    public static final int VERSAO_ATUAL = 1;

    public PacoteExportacao {
        eventos = eventos == null ? List.of() : List.copyOf(eventos);
    }

    public record EventoExportado(long idOrigem, String nome, String data, String local, String descricao,
                                  List<MidiaExportada> midias, List<String> compartilhadoCom) {
        public EventoExportado {
            midias = midias == null ? List.of() : List.copyOf(midias);
            compartilhadoCom = compartilhadoCom == null ? List.of() : List.copyOf(compartilhadoCom);
        }
    }

    public record MidiaExportada(long idOrigem, String tipo, String nomeArquivo, String mimeType, byte[] conteudo) {
        @Override
        public String toString() {
            return "MidiaExportada[" + nomeArquivo + ", " + (conteudo == null ? 0 : conteudo.length) + " bytes]";
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof MidiaExportada m && idOrigem == m.idOrigem
                    && java.util.Objects.equals(tipo, m.tipo) && java.util.Objects.equals(nomeArquivo, m.nomeArquivo)
                    && java.util.Objects.equals(mimeType, m.mimeType) && java.util.Arrays.equals(conteudo, m.conteudo);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(idOrigem, tipo, nomeArquivo, mimeType) * 31 + java.util.Arrays.hashCode(conteudo);
        }
    }
}
