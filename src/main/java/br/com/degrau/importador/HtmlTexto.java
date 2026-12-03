package br.com.degrau.importador;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converte a descrição em HTML das páginas de carreira em texto simples, com parágrafos e listas. */
public final class HtmlTexto {

    private static final Map<String, String> ENTIDADES = Map.ofEntries(
            Map.entry("amp", "&"), Map.entry("lt", "<"), Map.entry("gt", ">"), Map.entry("quot", "\""),
            Map.entry("apos", "'"), Map.entry("nbsp", " "), Map.entry("ndash", "–"), Map.entry("mdash", "—"),
            Map.entry("hellip", "…"), Map.entry("bull", "•"), Map.entry("middot", "·"), Map.entry("rsquo", "’"),
            Map.entry("lsquo", "‘"), Map.entry("ldquo", "“"), Map.entry("rdquo", "”"), Map.entry("aacute", "á"),
            Map.entry("eacute", "é"), Map.entry("iacute", "í"), Map.entry("oacute", "ó"), Map.entry("uacute", "ú"),
            Map.entry("atilde", "ã"), Map.entry("otilde", "õ"), Map.entry("acirc", "â"), Map.entry("ecirc", "ê"),
            Map.entry("ocirc", "ô"), Map.entry("agrave", "à"), Map.entry("ccedil", "ç"), Map.entry("Aacute", "Á"),
            Map.entry("Eacute", "É"), Map.entry("Iacute", "Í"), Map.entry("Oacute", "Ó"), Map.entry("Uacute", "Ú"),
            Map.entry("Atilde", "Ã"), Map.entry("Otilde", "Õ"), Map.entry("Ccedil", "Ç"));

    private static final Pattern ENTIDADE = Pattern.compile("&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);");
    private static final Pattern BLOCO_IGNORADO = Pattern.compile("(?is)<(script|style|head)[^>]*>.*?</\\1>");
    private static final Pattern ITEM = Pattern.compile("(?i)<li[^>]*>");
    private static final Pattern QUEBRA = Pattern.compile("(?i)<br\\s*/?>|</(p|div|h[1-6]|li|ul|ol|tr|section|article)>");
    private static final Pattern TAG = Pattern.compile("<[^>]+>");

    private HtmlTexto() {
    }

    /** Decodifica entidades HTML (&amp;, &#233;, &#xE9;, &nbsp;...). */
    public static String decodificar(String texto) {
        if (texto == null || texto.indexOf('&') < 0) {
            return texto;
        }
        Matcher m = ENTIDADE.matcher(texto);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String nome = m.group(1);
            String troca;
            try {
                if (nome.startsWith("#x") || nome.startsWith("#X")) {
                    troca = new String(Character.toChars(Integer.parseInt(nome.substring(2), 16)));
                } else if (nome.startsWith("#")) {
                    troca = new String(Character.toChars(Integer.parseInt(nome.substring(1))));
                } else {
                    troca = ENTIDADES.getOrDefault(nome, m.group());
                }
            } catch (IllegalArgumentException e) {
                troca = m.group();
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(troca));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /**
     * HTML → texto. Aceita também HTML "escapado" (o Greenhouse manda &lt;p&gt;...), que é decodificado antes.
     * Itens de lista viram "• item" e blocos viram parágrafos separados por linha em branco.
     */
    public static String paraTexto(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String t = html;
        if (!t.contains("<") && t.contains("&lt;")) {
            t = decodificar(t);
        }
        t = BLOCO_IGNORADO.matcher(t).replaceAll(" ");
        t = ITEM.matcher(t).replaceAll("\n• ");
        t = QUEBRA.matcher(t).replaceAll("\n");
        t = TAG.matcher(t).replaceAll(" ");
        t = decodificar(t);
        t = t.replace(' ', ' ').replace("\r", "");
        StringBuilder sb = new StringBuilder();
        int vazias = 0;
        for (String linha : t.split("\n")) {
            String limpa = linha.replaceAll("[ \\t]+", " ").trim();
            if (limpa.isEmpty() || limpa.equals("•")) {
                vazias++;
                continue;
            }
            if (sb.length() > 0) {
                boolean item = limpa.startsWith("• ");
                sb.append(vazias > 0 && !item ? "\n\n" : "\n");
            }
            sb.append(limpa);
            vazias = 0;
        }
        return sb.toString();
    }

    /** Corta o texto num limite, de preferência no fim de um parágrafo ou de uma linha. */
    public static String cortar(String texto, int limite) {
        if (texto == null || texto.length() <= limite) {
            return texto;
        }
        String parte = texto.substring(0, limite);
        int corte = parte.lastIndexOf("\n\n");
        if (corte < limite / 2) {
            corte = parte.lastIndexOf('\n');
        }
        if (corte < limite / 2) {
            corte = parte.lastIndexOf(' ');
        }
        return (corte > 0 ? parte.substring(0, corte) : parte).trim() + " …";
    }
}
