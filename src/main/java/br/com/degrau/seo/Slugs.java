package br.com.degrau.seo;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** URLs amigáveis: "Estágio em Java — BH" vira "estagio-em-java-bh". */
public final class Slugs {

    private static final Pattern ID_NO_FINAL = Pattern.compile("(?:^|-)(\\d{1,18})$");

    private Slugs() {
    }

    public static String slug(String texto) {
        return slug(texto, 90);
    }

    public static String slug(String texto, int maximo) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        String s = semAcento.toLowerCase(Locale.ROOT)
                .replace("c++", "cpp")
                .replace("c#", "csharp")
                .replace(".net", " dotnet")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (s.length() > maximo) {
            s = s.substring(0, maximo);
            int corte = s.lastIndexOf('-');
            if (corte > maximo / 2) {
                s = s.substring(0, corte);
            }
            s = s.replaceAll("-+$", "");
        }
        return s;
    }

    /** Slug da vaga: título + cidade (o id vai no final do endereço, separado). */
    public static String vaga(String titulo, String cidade) {
        return slug(cidade == null || cidade.isBlank() ? titulo : titulo + " " + cidade, 90);
    }

    /** Lê o id do final de "estagio-java-bh-123" (ou só "123"). */
    public static Long idNoFinal(String trecho) {
        if (trecho == null) {
            return null;
        }
        Matcher m = ID_NO_FINAL.matcher(trecho);
        return m.find() ? Long.valueOf(m.group(1)) : null;
    }
}
