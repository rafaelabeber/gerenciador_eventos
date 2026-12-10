package br.edu.prj.eventos.service.io;

import br.edu.prj.eventos.domain.FormatoExportacao;
import br.edu.prj.eventos.service.exception.ImportacaoException;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Formato texto: JSON UTF-8, com o conteúdo das mídias em Base64. */
public final class CodecJson implements CodecExportacao {

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .registerTypeAdapter(byte[].class, new Base64Adapter().nullSafe())
            .create();

    @Override
    public FormatoExportacao formato() {
        return FormatoExportacao.JSON;
    }

    @Override
    public void escrever(PacoteExportacao pacote, OutputStream saida) throws IOException {
        Writer w = new OutputStreamWriter(saida, StandardCharsets.UTF_8);
        gson.toJson(pacote, w);
        w.flush();
    }

    @Override
    public PacoteExportacao ler(InputStream entrada) throws IOException {
        try {
            Reader r = new InputStreamReader(entrada, StandardCharsets.UTF_8);
            PacoteExportacao p = gson.fromJson(r, PacoteExportacao.class);
            if (p == null) {
                throw new ImportacaoException("O arquivo JSON está vazio.");
            }
            return p;
        } catch (JsonParseException | IllegalArgumentException e) {
            throw new ImportacaoException("Arquivo JSON inválido ou corrompido: " + e.getMessage(), e);
        }
    }

    private static final class Base64Adapter extends TypeAdapter<byte[]> {
        @Override
        public void write(JsonWriter out, byte[] value) throws IOException {
            out.value(Base64.getEncoder().encodeToString(value));
        }

        @Override
        public byte[] read(JsonReader in) throws IOException {
            if (in.peek() != JsonToken.STRING) {
                throw new JsonParseException("conteúdo de mídia deve ser texto Base64");
            }
            return Base64.getDecoder().decode(in.nextString());
        }
    }
}
