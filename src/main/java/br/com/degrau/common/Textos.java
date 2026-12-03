package br.com.degrau.common;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Utilitários para limpar e validar textos vindos dos formulários. */
public final class Textos {

    private Textos() {
    }

    /** Remove espaços; texto vazio vira null. */
    public static String limpar(String valor) {
        if (valor == null) {
            return null;
        }
        String t = valor.trim();
        return t.isEmpty() ? null : t;
    }

    public static String email(String valor) {
        return valor == null ? null : valor.trim().toLowerCase(Locale.ROOT);
    }

    /** Valida um link http(s). Aceita "github.com/fulano" e completa com https://. */
    public static String url(String valor, String campo) {
        String t = limpar(valor);
        if (t == null) {
            return null;
        }
        if (!t.startsWith("http://") && !t.startsWith("https://")) {
            t = "https://" + t;
        }
        try {
            URI uri = URI.create(t);
            String host = uri.getHost();
            if (host == null || !host.contains(".")) {
                throw new IllegalArgumentException("sem domínio");
            }
        } catch (IllegalArgumentException e) {
            throw ApiException.invalido("O link informado em \"" + campo + "\" não é válido.");
        }
        if (t.length() > 500) {
            throw ApiException.invalido("O link informado em \"" + campo + "\" é muito longo.");
        }
        return t;
    }

    /** Sigla de estado (UF) com duas letras. */
    public static String uf(String valor) {
        String t = limpar(valor);
        if (t == null) {
            return null;
        }
        t = t.toUpperCase(Locale.ROOT);
        if (!t.matches("[A-Z]{2}")) {
            throw ApiException.invalido("Estado inválido. Use a sigla, por exemplo: MG.");
        }
        return t;
    }

    /** Normaliza uma lista separada por vírgulas ("Java, Spring, SQL") com no máximo 300 caracteres. */
    public static String tags(String valor) {
        if (valor == null) {
            return null;
        }
        Set<String> unicas = new LinkedHashSet<>();
        for (String parte : valor.split(",")) {
            String t = parte.trim();
            if (!t.isEmpty()) {
                unicas.add(t.length() > 40 ? t.substring(0, 40) : t);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String t : unicas) {
            int tamanhoNovo = sb.length() + (sb.length() > 0 ? 2 : 0) + t.length();
            if (tamanhoNovo > 300) {
                break;
            }
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(t);
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    public static List<String> listaTags(String valor) {
        if (valor == null || valor.isBlank()) {
            return List.of();
        }
        return new ArrayList<>(Arrays.stream(valor.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList());
    }
}
