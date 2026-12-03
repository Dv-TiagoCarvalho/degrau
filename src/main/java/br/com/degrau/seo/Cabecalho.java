package br.com.degrau.seo;

import java.util.List;

/** Monta as tags do &lt;head&gt;: descrição, canonical, robots, Open Graph e JSON-LD. */
public final class Cabecalho {

    private Cabecalho() {
    }

    public static String tags(String marca, String urlBase, String caminhoCanonico, String titulo, String descricao,
            boolean indexar, List<String> jsonLd, String verificacaoGoogle) {
        String canonical = urlBase + caminhoCanonico;
        StringBuilder sb = new StringBuilder();
        sb.append("<meta name=\"description\" content=\"").append(Html.esc(descricao)).append("\">\n");
        sb.append("<link rel=\"canonical\" href=\"").append(Html.esc(canonical)).append("\">\n");
        if (!indexar) {
            sb.append("<meta name=\"robots\" content=\"noindex, follow\">\n");
        }
        sb.append("<meta property=\"og:type\" content=\"website\">\n");
        sb.append("<meta property=\"og:site_name\" content=\"").append(Html.esc(marca)).append("\">\n");
        sb.append("<meta property=\"og:locale\" content=\"pt_BR\">\n");
        sb.append("<meta property=\"og:title\" content=\"").append(Html.esc(titulo)).append("\">\n");
        sb.append("<meta property=\"og:description\" content=\"").append(Html.esc(descricao)).append("\">\n");
        sb.append("<meta property=\"og:url\" content=\"").append(Html.esc(canonical)).append("\">\n");
        sb.append("<meta property=\"og:image\" content=\"").append(Html.esc(urlBase)).append("/img/og.png\">\n");
        sb.append("<meta property=\"og:image:width\" content=\"1200\">\n");
        sb.append("<meta property=\"og:image:height\" content=\"630\">\n");
        sb.append("<meta name=\"twitter:card\" content=\"summary_large_image\">\n");
        if (verificacaoGoogle != null && !verificacaoGoogle.isBlank()) {
            sb.append("<meta name=\"google-site-verification\" content=\"").append(Html.esc(verificacaoGoogle.trim()))
                    .append("\">\n");
        }
        if (jsonLd != null) {
            for (String json : jsonLd) {
                sb.append("<script type=\"application/ld+json\">").append(json).append("</script>\n");
            }
        }
        return sb.toString();
    }

    /** Corta a descrição em ~155 caracteres sem quebrar palavra. */
    public static String resumo(String texto, int maximo) {
        if (texto == null) {
            return "";
        }
        String limpo = texto.replaceAll("\\s+", " ").trim();
        if (limpo.length() <= maximo) {
            return limpo;
        }
        String corte = limpo.substring(0, maximo - 1);
        int espaco = corte.lastIndexOf(' ');
        return (espaco > maximo / 2 ? corte.substring(0, espaco) : corte).replaceAll("[,.;:\\s]+$", "") + "…";
    }
}
