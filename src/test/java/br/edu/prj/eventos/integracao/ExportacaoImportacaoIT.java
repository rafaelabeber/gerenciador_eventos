package br.edu.prj.eventos.integracao;

import static org.assertj.core.api.Assertions.assertThat;

import br.edu.prj.eventos.domain.Evento;
import br.edu.prj.eventos.domain.FormatoExportacao;
import br.edu.prj.eventos.domain.RelatorioImportacao;
import br.edu.prj.eventos.support.AmbienteTeste;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Exportação e restauração (importação) com mídias e compartilhamentos, em JSON e binário. */
class ExportacaoImportacaoIT {

    @TempDir
    Path dir;

    @ParameterizedTest
    @EnumSource(FormatoExportacao.class)
    @DisplayName("exporta, importa em outra base, remapeia ids e restaura mídias e compartilhamentos")
    void idaEVolta(FormatoExportacao formato) throws Exception {
        AmbienteTeste origem = AmbienteTeste.comDemo(dir.resolve("origem"));
        origem.entrar(AmbienteTeste.AUTOR);
        List<Evento> originais = origem.ctx().eventos().listarMeus(null, null, null, null).valor();
        Path arquivo = dir.resolve("export");
        var exp = origem.ctx().exportacao().exportar(arquivo, formato);
        assertThat(exp.valor()).isEqualTo(originais.size());
        Path gerado = dir.resolve("export." + formato.extensao());
        assertThat(gerado).exists();

        AmbienteTeste destino = AmbienteTeste.comDemo(dir.resolve("destino"));
        destino.entrar(AmbienteTeste.AUTOR2); // outro autor importa
        RelatorioImportacao r = destino.ctx().exportacao().importar(gerado).valor();
        assertThat(r.eventosImportados()).isEqualTo(originais.size());
        assertThat(r.midiasImportadas()).isEqualTo(4);
        assertThat(r.compartilhamentosImportados()).isEqualTo(3);
        assertThat(r.resumo()).contains("Eventos importados");
        List<Evento> importados = destino.ctx().eventos().listarMeus("Viagem", null, null, null).valor();
        assertThat(importados).hasSize(1);
        assertThat(destino.ctx().midias().listar(importados.get(0).id()).valor()).hasSize(3);

        // reimportar não duplica
        RelatorioImportacao r2 = destino.ctx().exportacao().importar(gerado).valor();
        assertThat(r2.eventosImportados()).isZero();
        assertThat(r2.eventosIgnorados()).isEqualTo(originais.size());
        assertThat(r2.avisos()).isNotEmpty();
    }

    @Test
    @DisplayName("visualizador inexistente no destino gera aviso, não erro")
    void visualizadorAusenteGeraAviso() throws Exception {
        AmbienteTeste origem = AmbienteTeste.comDemo(dir.resolve("o"));
        origem.entrar(AmbienteTeste.AUTOR);
        Path arq = dir.resolve("e.json");
        origem.ctx().exportacao().exportar(arq, FormatoExportacao.JSON);
        String json = Files.readString(arq).replace("\"visualizador\"", "\"naoexiste\"");
        Files.writeString(arq, json);
        AmbienteTeste destino = AmbienteTeste.vazio(dir.resolve("d"));
        destino.entrar(AmbienteTeste.ADMIN);
        destino.ctx().usuarios().salvar(null, "Autor", "autor", br.edu.prj.eventos.domain.Perfil.AUTOR,
                "Autor@123".toCharArray(), "Autor@123".toCharArray());
        destino.entrar(AmbienteTeste.AUTOR);
        RelatorioImportacao r = destino.ctx().exportacao().importar(arq).valor();
        assertThat(r.compartilhamentosImportados()).isZero();
        assertThat(r.avisos()).anyMatch(a -> a.contains("naoexiste"));
    }

    @Test
    @DisplayName("arquivo corrompido ou inválido: importação falha sem gravar nada (rollback)")
    void arquivoInvalidoNaoAlteraBase() throws Exception {
        AmbienteTeste amb = AmbienteTeste.comDemo(dir);
        amb.entrar(AmbienteTeste.AUTOR);
        int antes = amb.ctx().eventos().listarMeus(null, null, null, null).valor().size();

        Path corrompido = dir.resolve("x.gevt");
        Files.write(corrompido, "GEVTlixo".getBytes(StandardCharsets.UTF_8));
        assertThat(amb.ctx().exportacao().importar(corrompido).mensagem().orElseThrow()).isNotBlank();

        Path jsonRuim = dir.resolve("x.json");
        Files.writeString(jsonRuim, "{ isto não é json");
        assertThat(amb.ctx().exportacao().importar(jsonRuim).falhou()).isTrue();

        // primeiro evento válido, segundo com data inválida -> nada deve ser gravado
        Path parcial = dir.resolve("p.json");
        Files.writeString(parcial, "{\"versao\":1,\"eventos\":["
                + "{\"idOrigem\":1,\"nome\":\"Valido\",\"data\":\"2026-01-01\",\"local\":\"L\"},"
                + "{\"idOrigem\":2,\"nome\":\"Invalido\",\"data\":\"2026-02-31\",\"local\":\"L\"}]}");
        assertThat(amb.ctx().exportacao().importar(parcial).mensagem().orElseThrow()).contains("Data inválida");

        Path midiaRuim = dir.resolve("m.json");
        Files.writeString(midiaRuim, "{\"versao\":1,\"eventos\":[{\"idOrigem\":1,\"nome\":\"Com mídia\","
                + "\"data\":\"2026-01-01\",\"local\":\"L\",\"midias\":[{\"nomeArquivo\":\"x.png\",\"conteudo\":\"AAAA\"}]}]}");
        assertThat(amb.ctx().exportacao().importar(midiaRuim).mensagem().orElseThrow()).contains("Mídia inválida");

        Path versao = dir.resolve("v.json");
        Files.writeString(versao, "{\"versao\":99,\"eventos\":[]}");
        assertThat(amb.ctx().exportacao().importar(versao).mensagem().orElseThrow()).contains("Versão");

        assertThat(amb.ctx().exportacao().importar(dir.resolve("naoexiste.json")).falhou()).isTrue();
        Path txt = dir.resolve("a.txt");
        Files.writeString(txt, "x");
        assertThat(amb.ctx().exportacao().importar(txt).mensagem().orElseThrow()).contains("Extensão");

        assertThat(amb.ctx().eventos().listarMeus(null, null, null, null).valor()).hasSize(antes);
    }

    @Test
    void somenteAutorExportaEImporta() {
        AmbienteTeste amb = AmbienteTeste.comDemo(dir);
        amb.entrar(AmbienteTeste.VISUALIZADOR);
        assertThat(amb.ctx().exportacao().exportar(dir.resolve("a.json"), FormatoExportacao.JSON).falhou()).isTrue();
        assertThat(dir.resolve("a.json")).doesNotExist();
    }
}
