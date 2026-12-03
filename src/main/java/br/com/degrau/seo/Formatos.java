package br.com.degrau.seo;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Formatos brasileiros usados nas páginas (mesmas regras do front-end em ui.js). */
public final class Formatos {

    public static final Locale BR = Locale.forLanguageTag("pt-BR");
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter DATA_LONGA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", BR);
    private static final DateTimeFormatter MES_ANO = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", BR);

    private Formatos() {
    }

    public static String dinheiro(BigDecimal valor) {
        NumberFormat f = NumberFormat.getCurrencyInstance(BR);
        f.setMaximumFractionDigits(0);
        f.setMinimumFractionDigits(0);
        return f.format(valor);
    }

    public static String numero(BigDecimal valor) {
        NumberFormat f = NumberFormat.getIntegerInstance(BR);
        return f.format(valor);
    }

    /** "Bolsa R$ 1.800", "R$ 3.200 – 4.000" ou "A combinar". */
    public static String salario(String contrato, BigDecimal min, BigDecimal max) {
        String prefixo = "ESTAGIO".equals(contrato) || "APRENDIZ".equals(contrato) ? "Bolsa " : "";
        if (min != null && max != null && min.compareTo(max) != 0) {
            return prefixo + dinheiro(min) + " – " + numero(max);
        }
        if (min != null || max != null) {
            return prefixo + dinheiro(min != null ? min : max);
        }
        return "A combinar";
    }

    public static String data(LocalDateTime data) {
        return data == null ? "" : DATA_LONGA.format(data);
    }

    public static String mesAno(LocalDateTime data) {
        return data == null ? "" : MES_ANO.format(data);
    }

    public static String tempoAtras(LocalDateTime criada, LocalDateTime agora) {
        long dias = Duration.between(criada.toLocalDate().atStartOfDay(), agora.toLocalDate().atStartOfDay()).toDays();
        if (dias <= 0) {
            return "Publicada hoje";
        }
        if (dias == 1) {
            return "Publicada ontem";
        }
        if (dias < 30) {
            return "Publicada há " + dias + " dias";
        }
        return "Publicada em " + data(criada);
    }

    /** Data no formato ISO 8601 com fuso, como o Google pede: 2026-11-29T16:05:07-03:00. */
    public static String iso(LocalDateTime data) {
        return data.truncatedTo(ChronoUnit.SECONDS).atZone(FUSO).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    public static String iniciais(String nome) {
        String[] partes = (nome == null ? "?" : nome.trim()).split("\\s+");
        String a = partes.length > 0 && !partes[0].isEmpty() ? partes[0].substring(0, 1) : "?";
        String b = partes.length > 1 && !partes[1].isEmpty() ? partes[1].substring(0, 1) : "";
        return (a + b).toUpperCase(Locale.ROOT);
    }

    private static final String[][] CORES_LOGO = {
        {"#14171F", "#FFFFFF"}, {"#2346F5", "#FFFFFF"}, {"#F5A524", "#14171F"},
        {"#E3E4DD", "#14171F"}, {"#047857", "#FFFFFF"}, {"#6D28D9", "#FFFFFF"},
    };

    /** Mesma cor de "logo" que o front-end calcula para cada empresa. */
    public static String[] corLogo(String nome) {
        int soma = 0;
        String texto = nome == null ? "" : nome;
        for (int i = 0; i < texto.length(); ) {
            int cp = texto.codePointAt(i);
            soma = (soma + texto.charAt(i)) % 997;
            i += Character.charCount(cp);
        }
        return CORES_LOGO[soma % CORES_LOGO.length];
    }
}
