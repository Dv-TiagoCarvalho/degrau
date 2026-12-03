package br.com.degrau.seo;

/**
 * Preenche as páginas HTML do site (em static/) no servidor.
 * Marcadores aceitos: &lt;title&gt;...&lt;/title&gt;, &lt;!--NOME--&gt; e regiões &lt;!--NOME--&gt;...&lt;!--/NOME--&gt;.
 */
public final class Modelo {

    private final String html;

    private Modelo(String html) {
        this.html = html;
    }

    public static Modelo de(String html) {
        return new Modelo(html);
    }

    public Modelo titulo(String titulo) {
        int inicio = html.indexOf("<title>");
        int fim = html.indexOf("</title>", inicio);
        if (inicio < 0 || fim < 0) {
            return this;
        }
        return new Modelo(html.substring(0, inicio) + "<title>" + Html.esc(titulo) + html.substring(fim));
    }

    /** Troca a região &lt;!--NOME--&gt;...&lt;!--/NOME--&gt; (ou só o marcador &lt;!--NOME--&gt;) pelo conteúdo. */
    public Modelo regiao(String nome, String conteudo) {
        String abre = "<!--" + nome + "-->";
        String fecha = "<!--/" + nome + "-->";
        int inicio = html.indexOf(abre);
        if (inicio < 0) {
            return this;
        }
        int fim = html.indexOf(fecha, inicio);
        int depois = fim >= 0 ? fim + fecha.length() : inicio + abre.length();
        return new Modelo(html.substring(0, inicio) + conteudo + html.substring(depois));
    }

    public String html() {
        return html;
    }
}
