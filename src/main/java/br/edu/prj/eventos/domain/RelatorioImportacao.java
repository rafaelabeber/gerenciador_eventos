package br.edu.prj.eventos.domain;

import java.util.List;

/** Resumo de uma importação concluída. */
public record RelatorioImportacao(int eventosImportados, int eventosIgnorados, int midiasImportadas,
                                  int compartilhamentosImportados, List<String> avisos) {

    public RelatorioImportacao {
        avisos = List.copyOf(avisos);
    }

    public String resumo() {
        StringBuilder sb = new StringBuilder()
                .append("Eventos importados: ").append(eventosImportados).append('\n')
                .append("Eventos ignorados (já existentes): ").append(eventosIgnorados).append('\n')
                .append("Mídias importadas: ").append(midiasImportadas).append('\n')
                .append("Compartilhamentos restaurados: ").append(compartilhamentosImportados);
        if (!avisos.isEmpty()) {
            sb.append("\n\nAvisos:");
            avisos.forEach(a -> sb.append("\n • ").append(a));
        }
        return sb.toString();
    }
}
