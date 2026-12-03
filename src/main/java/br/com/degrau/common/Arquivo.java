package br.com.degrau.common;

/** Arquivo pronto para download (ex.: currículo em PDF). */
public record Arquivo(String nome, String tipo, byte[] conteudo) {
}
