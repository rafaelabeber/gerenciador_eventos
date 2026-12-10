package br.edu.prj.eventos.service.midia;

/** Resultado da validação de uma mídia: formato reconhecido, nome seguro, conteúdo e miniatura (imagens). */
public record MidiaProcessada(FormatoMidia formato, String nomeArquivo, byte[] conteudo, byte[] miniatura) {
}
