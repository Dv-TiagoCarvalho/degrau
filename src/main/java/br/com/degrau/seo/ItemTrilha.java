package br.com.degrau.seo;

/** Um passo do caminho "Início › Vagas › Java › ..." (caminho null = página atual). */
public record ItemTrilha(String nome, String caminho) {
}
