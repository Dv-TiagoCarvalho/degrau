package br.com.degrau.seo;

/** Escapa texto para HTML. Tudo que vem do banco passa por aqui antes de ir para a página. */
public final class Html {

    private Html() {
    }

    public static String esc(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(texto.length() + 16);
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Texto com quebras de linha vira HTML com &lt;br&gt;. */
    public static String comQuebras(String texto) {
        return esc(texto).replace("\r\n", "\n").replace("\n", "<br>");
    }

    /** Só aceita links http(s); qualquer outra coisa vira "#". */
    public static String link(String url) {
        if (url == null) {
            return "#";
        }
        String t = url.trim();
        return t.startsWith("https://") || t.startsWith("http://") ? esc(t) : "#";
    }
}
