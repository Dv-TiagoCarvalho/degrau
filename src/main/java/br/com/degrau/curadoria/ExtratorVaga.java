package br.com.degrau.curadoria;

import br.com.degrau.importador.Classificador;
import br.com.degrau.importador.HtmlTexto;
import br.com.degrau.vaga.Area;
import br.com.degrau.vaga.Contrato;
import br.com.degrau.vaga.Modelo;
import br.com.degrau.vaga.Nivel;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lê os dados de uma página de vaga. A maioria dos sites de carreira publica a vaga no formato JobPosting
 * (schema.org), feito para o Google ler; quando não há, usa o título e a descrição da página.
 */
public final class ExtratorVaga {

    public record Sugestao(String titulo, String empresaNome, String descricao, String requisitos, String beneficios,
            Area area, Nivel nivel, Modelo modelo, Contrato contrato, String cidade, String estado,
            BigDecimal salarioMin, BigDecimal salarioMax, String tecnologias, String linkExterno,
            LocalDate validaAte, boolean dadosEstruturados, List<String> avisos) {
    }

    private static final Pattern JSON_LD = Pattern.compile(
            "(?is)<script[^>]+type\\s*=\\s*[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>");
    private static final Pattern META = Pattern.compile(
            "(?is)<meta\\s+[^>]*(?:property|name)\\s*=\\s*[\"']([^\"']+)[\"'][^>]*content\\s*=\\s*[\"']([^\"']*)[\"'][^>]*>");
    private static final Pattern META_INVERTIDA = Pattern.compile(
            "(?is)<meta\\s+[^>]*content\\s*=\\s*[\"']([^\"']*)[\"'][^>]*(?:property|name)\\s*=\\s*[\"']([^\"']+)[\"'][^>]*>");
    private static final Pattern TITULO = Pattern.compile("(?is)<title[^>]*>(.*?)</title>");

    private ExtratorVaga() {
    }

    /** O nó JobPosting da página, se houver (pode estar solto, numa lista ou dentro de "@graph"). */
    static Optional<JsonNode> jobPosting(String html, JsonMapper json) {
        Matcher m = JSON_LD.matcher(html == null ? "" : html);
        while (m.find()) {
            try {
                Optional<JsonNode> achado = procurar(json.readTree(m.group(1).trim()), 0);
                if (achado.isPresent()) {
                    return achado;
                }
            } catch (RuntimeException jsonInvalido) {
                // bloco mal formado: tenta o próximo
            }
        }
        return Optional.empty();
    }

    private static Optional<JsonNode> procurar(JsonNode no, int profundidade) {
        if (no == null || profundidade > 4) {
            return Optional.empty();
        }
        if (no.isArray()) {
            for (JsonNode item : no) {
                Optional<JsonNode> achado = procurar(item, profundidade + 1);
                if (achado.isPresent()) {
                    return achado;
                }
            }
            return Optional.empty();
        }
        if (!no.isObject()) {
            return Optional.empty();
        }
        JsonNode tipo = no.path("@type");
        boolean ehVaga = tipo.isString() ? tipo.asString().equalsIgnoreCase("JobPosting") : contem(tipo, "JobPosting");
        if (ehVaga) {
            return Optional.of(no);
        }
        return procurar(no.get("@graph"), profundidade + 1);
    }

    private static boolean contem(JsonNode lista, String valor) {
        if (lista.isArray()) {
            for (JsonNode item : lista) {
                if (item.isString() && item.asString().equalsIgnoreCase(valor)) {
                    return true;
                }
            }
        }
        return false;
    }

    static Sugestao extrair(String html, String url, JsonMapper json) {
        List<String> avisos = new ArrayList<>();
        Optional<JsonNode> vaga = jobPosting(html, json);
        String titulo;
        String empresa;
        String descricaoHtml;
        String local = "";
        String dicaModelo = "";
        String tipoEmprego = "";
        BigDecimal min = null;
        BigDecimal max = null;
        LocalDate validaAte = null;
        if (vaga.isPresent()) {
            JsonNode v = vaga.get();
            titulo = texto(v.path("title"));
            JsonNode org = v.path("hiringOrganization");
            empresa = org.isString() ? org.asString() : texto(org.path("name"));
            descricaoHtml = texto(v.path("description"));
            local = local(v.path("jobLocation"));
            dicaModelo = texto(v.path("jobLocationType")) + " " + lista(v.path("applicantLocationRequirements"));
            tipoEmprego = v.path("employmentType").isArray() ? lista(v.path("employmentType"))
                    : texto(v.path("employmentType"));
            JsonNode salario = v.path("baseSalary").path("value");
            String unidade = Classificador.normalizar(texto(salario.path("unitText")));
            if (unidade.isEmpty() || unidade.contains("month") || unidade.contains("mes")) {
                min = numero(salario.path("minValue"), salario.path("value"));
                max = numero(salario.path("maxValue"), salario.path("value"));
            }
            validaAte = data(texto(v.path("validThrough")));
        } else {
            avisos.add("Esta página não publica os dados da vaga no formato padrão. Preenchi só o que deu; confira tudo.");
            titulo = meta(html, "og:title");
            if (titulo.isEmpty()) {
                Matcher t = TITULO.matcher(html == null ? "" : html);
                titulo = t.find() ? HtmlTexto.decodificar(t.group(1)).trim() : "";
            }
            empresa = meta(html, "og:site_name");
            descricaoHtml = meta(html, "og:description");
            if (descricaoHtml.isEmpty()) {
                descricaoHtml = meta(html, "description");
            }
        }
        return montar(titulo, empresa, descricaoHtml, local, dicaModelo, tipoEmprego, min, max, validaAte, url,
                vaga.isPresent(), avisos);
    }

    /** Vaga lida direto da API pública do Greenhouse (uma vaga só). */
    static Sugestao deGreenhouse(JsonNode j, String empresa, String url) {
        List<String> avisos = new ArrayList<>();
        List<String> departamentos = new ArrayList<>();
        for (JsonNode d : j.path("departments")) {
            String nome = texto(d.path("name"));
            if (!nome.isEmpty()) {
                departamentos.add(nome);
            }
        }
        Sugestao s = montar(texto(j.path("title")), empresa, texto(j.path("content")), texto(j.path("location").path("name")),
                "", "", null, null, null, url, true, avisos);
        return departamentos.isEmpty() ? s : comArea(s, Classificador.area(s.titulo(), String.join(" ", departamentos),
                s.descricao()));
    }

    /** Vaga lida direto da API pública do Lever (uma vaga só). */
    static Sugestao deLever(JsonNode j, String empresa, String url) {
        StringBuilder html = new StringBuilder(texto(j.path("description")));
        for (JsonNode bloco : j.path("lists")) {
            html.append("<h3>").append(texto(bloco.path("text"))).append("</h3><ul>")
                    .append(texto(bloco.path("content"))).append("</ul>");
        }
        html.append(texto(j.path("additional")));
        JsonNode cat = j.path("categories");
        String local = texto(cat.path("location")) + " " + texto(j.path("country"));
        Sugestao s = montar(texto(j.path("text")), empresa, html.toString(), local.trim(),
                texto(j.path("workplaceType")), texto(cat.path("commitment")), null, null, null, url, true,
                new ArrayList<>());
        String departamento = texto(cat.path("department")) + " " + texto(cat.path("team"));
        return comArea(s, Classificador.area(s.titulo(), departamento, s.descricao()));
    }

    private static Sugestao comArea(Sugestao s, Area area) {
        return new Sugestao(s.titulo(), s.empresaNome(), s.descricao(), s.requisitos(), s.beneficios(), area, s.nivel(),
                s.modelo(), s.contrato(), s.cidade(), s.estado(), s.salarioMin(), s.salarioMax(), s.tecnologias(),
                s.linkExterno(), s.validaAte(), s.dadosEstruturados(), s.avisos());
    }

    private static Sugestao montar(String titulo, String empresa, String descricaoHtml, String local,
            String dicaModelo, String tipoEmprego, BigDecimal min, BigDecimal max, LocalDate validaAte, String url,
            boolean estruturado, List<String> avisos) {
        titulo = HtmlTexto.decodificar(titulo).replaceAll("\\s+", " ").trim();
        empresa = limparEmpresa(HtmlTexto.decodificar(empresa).trim(), titulo, url, avisos);
        titulo = Classificador.limparTitulo(titulo, empresa == null ? "" : empresa);
        String[] partes = separarSecoes(HtmlTexto.paraTexto(HtmlTexto.decodificar(descricaoHtml)));
        String descricao = HtmlTexto.cortar(partes[0], 10000);
        String requisitos = HtmlTexto.cortar(partes[1], 5000);
        String beneficios = HtmlTexto.cortar(partes[2], 3000);

        Nivel nivel = Classificador.nivel(titulo).orElse(null);
        String tipo = Classificador.normalizar(tipoEmprego);
        if (nivel == null && tipo.contains("intern")) {
            nivel = Nivel.ESTAGIO;
        }
        if (nivel == null) {
            avisos.add("Não identifiquei o nível pelo título. Confira se a vaga é mesmo de início de carreira.");
        }
        Optional<String[]> cidadeUf = Classificador.cidadeUf(local);
        if (cidadeUf.isEmpty() && !local.isBlank()) {
            avisos.add("Local informado pela empresa: " + local + ". Confira cidade e estado.");
        }
        String dica = dicaModelo.contains("TELECOMMUTE") ? "remote" : dicaModelo;
        Modelo modelo = Classificador.modelo(dica, local, titulo, descricao);
        String compromisso = tipo.contains("contract") ? "contract" : tipo.contains("temporary") ? "temporary" : "";
        if (validaAte != null && validaAte.isBefore(LocalDate.now())) {
            avisos.add("A página diz que a vaga terminou em " + validaAte + ". Talvez ela já esteja encerrada.");
        }
        if (titulo.isEmpty()) {
            avisos.add("Não encontrei o título da vaga.");
        }
        avisos.add("Reescreva a descrição com suas palavras e confira os campos antes de publicar.");
        return new Sugestao(
                vazioParaNulo(HtmlTexto.cortar(titulo, 140)),
                empresa == null ? null : vazioParaNulo(HtmlTexto.cortar(empresa, 120)),
                vazioParaNulo(descricao),
                vazioParaNulo(requisitos),
                vazioParaNulo(beneficios),
                Classificador.area(titulo, null, descricao),
                nivel,
                modelo,
                nivel == null ? null : Classificador.contrato(nivel, compromisso),
                cidadeUf.map(c -> HtmlTexto.cortar(c[0], 80)).orElse(null),
                cidadeUf.map(c -> c[1]).orElse(null),
                min, max,
                vazioParaNulo(Classificador.tecnologias(titulo, descricao)),
                url,
                validaAte,
                estruturado,
                avisos);
    }

    // Títulos de seção variam muito ("Ingredientes que buscamos", "O que esperamos de você"): procura palavras-chave.
    private static final Pattern TITULO_REQUISITOS = Pattern.compile(
            "requisit|qualifica|buscamos|procuramos|esperamos|precisamos de|o que voce precisa|sobre voce|"
                    + "diferencia|desejave|conhecimento|habilidade|competencia|perfil|formacao|para realcar|"
                    + "requirement|qualification|looking for|nice to have|preferred|bonus point|about you|who you are|"
                    + "\\bskills\\b|what you('ll| will) need|must have");
    private static final Pattern TITULO_BENEFICIOS = Pattern.compile(
            "benefic|oferecemos|vantagens|por que (trabalhar|fazer parte|vir)|remuneracao|o que voce (vai )?(ter|encontra|recebe)|"
                    + "benefits|perks|what we offer|why (join|work)");
    private static final Pattern TITULO_DESCRICAO = Pattern.compile(
            "responsabilidad|atividade|atribuic|dia a dia|cardapio|desafio|o que voce (vai|ira) fazer|sobre|"
                    + "responsibilit|what you('ll| will) do|the role|about (us|the)|who we are|quem somos");

    /**
     * Separa o texto em [descrição, requisitos, benefícios] pelos títulos das seções ("Requisitos", "O que oferecemos"...).
     * Um título é uma linha curta, que não começa com marcador de item.
     */
    static String[] separarSecoes(String texto) {
        StringBuilder[] secoes = {new StringBuilder(), new StringBuilder(), new StringBuilder()};
        int atual = 0;
        for (String linha : (texto == null ? "" : texto).split("\n", -1)) {
            String limpa = linha.trim();
            if (!limpa.isEmpty() && limpa.length() <= 60 && limpa.split("\\s+").length <= 8 && !limpa.startsWith("•")) {
                String t = Classificador.normalizar(limpa).replaceAll("^[^a-z]+", "");
                if (TITULO_REQUISITOS.matcher(t).find()) {
                    atual = 1;
                } else if (TITULO_BENEFICIOS.matcher(t).find()) {
                    atual = 2;
                } else if (TITULO_DESCRICAO.matcher(t).find()) {
                    atual = 0;
                }
            }
            secoes[atual].append(linha).append('\n');
        }
        String[] resultado = new String[3];
        for (int i = 0; i < 3; i++) {
            resultado[i] = secoes[i].toString().replaceAll("\n{3,}", "\n\n").trim();
        }
        // sem descrição sobrando (tudo era requisito): devolve o texto inteiro como descrição
        if (resultado[0].length() < 40 && texto != null && !texto.isBlank()) {
            resultado[0] = texto.trim();
            resultado[1] = "";
            resultado[2] = "";
        }
        return resultado;
    }

    private static final Pattern SEPARADOR_EMPRESA = Pattern.compile("\\s+[|\u2013\u2014-]\\s+");
    private static final Pattern SUFIXO_GENERICO = Pattern.compile(
            "(?i)\\s*[|\u2013\u2014-]?\\s*(programa de est[aá]gio.*|vagas?( em| de| na)?.*|carreiras?|trabalhe conosco|careers?|jobs)$");
    private static final Pattern NOME_GENERICO = Pattern.compile(
            "^(programa|inscri|vaga|estagi|estagio|banco de talentos|trabalhe conosco|carreira|careers?|jobs?)\\b");

    /**
     * Limpa o nome da empresa que veio da página. Páginas de carreira (Gupy e outras) costumam trazer o nome da página
     * ("Pague Menos | Vagas em Tecnologia"), o nome do programa ("Programa de Estágio 2027") ou até o título da vaga.
     * Se não sobrar um nome confiável, tenta o endereço (empresa.gupy.io) e avisa para conferir.
     */
    static String limparEmpresa(String bruto, String titulo, String url, List<String> avisos) {
        String e = bruto == null ? "" : bruto.trim();
        String[] partes = SEPARADOR_EMPRESA.split(e, 2);
        e = partes.length > 0 ? partes[0].trim() : e;
        e = SUFIXO_GENERICO.matcher(e).replaceAll("").trim();
        String n = Classificador.normalizar(e);
        String t = Classificador.normalizar(titulo);
        boolean ruim = n.isEmpty() || NOME_GENERICO.matcher(n).find() || n.equals(t)
                || (n.length() > 12 && t.contains(n)) || e.length() > 80;
        if (!ruim) {
            if (!e.equals(bruto == null ? "" : bruto.trim())) {
                avisos.add("Ajustei o nome da empresa para \"" + e + "\". Confira.");
            }
            return e;
        }
        String host = "";
        try {
            host = java.net.URI.create(url).getHost();
        } catch (RuntimeException ignorada) {
            // link estranho: fica sem sugestão
        }
        if (host != null && host.toLowerCase(java.util.Locale.ROOT).endsWith(".gupy.io")) {
            String sub = host.substring(0, host.toLowerCase(java.util.Locale.ROOT).indexOf(".gupy.io"));
            if (!sub.isBlank() && !sub.contains(".")) {
                String nome = sub.length() <= 4 ? sub.toUpperCase(java.util.Locale.ROOT)
                        : Character.toUpperCase(sub.charAt(0)) + sub.substring(1);
                avisos.add("Não achei o nome da empresa na página. Coloquei \"" + nome
                        + "\", tirado do endereço da vaga. Confira e corrija se precisar.");
                return nome;
            }
        }
        avisos.add("Não achei o nome da empresa na página. Preencha à mão.");
        return null;
    }

    /** A página diz claramente que a vaga acabou? (data de validade vencida no JobPosting) */
    static boolean validadeVencida(String html, JsonMapper json) {
        return jobPosting(html, json)
                .map(v -> data(texto(v.path("validThrough"))))
                .map(d -> d != null && d.isBefore(LocalDate.now().minusDays(1)))
                .orElse(false);
    }

    private static String local(JsonNode locais) {
        List<String> partes = new ArrayList<>();
        for (JsonNode l : locais.isArray() ? locais : List.of(locais)) {
            JsonNode end = l.path("address");
            String cidade = texto(end.path("addressLocality"));
            String uf = texto(end.path("addressRegion"));
            String pais = end.path("addressCountry").isObject() ? texto(end.path("addressCountry").path("name"))
                    : texto(end.path("addressCountry"));
            String junto = String.join(", ", List.of(cidade, uf, pais).stream().filter(s -> !s.isBlank()).toList());
            if (!junto.isBlank() && !partes.contains(junto)) {
                partes.add(junto);
            }
        }
        return String.join(" | ", partes);
    }

    private static String lista(JsonNode no) {
        List<String> partes = new ArrayList<>();
        for (JsonNode item : no.isArray() ? no : List.of(no)) {
            String t = item.isObject() ? texto(item.path("name")) : texto(item);
            if (!t.isBlank()) {
                partes.add(t);
            }
        }
        return String.join(" ", partes);
    }

    private static BigDecimal numero(JsonNode... opcoes) {
        for (JsonNode n : opcoes) {
            if (n.isNumber() && n.asDouble() > 0) {
                return BigDecimal.valueOf(n.asDouble()).stripTrailingZeros();
            }
            if (n.isString()) {
                try {
                    double d = Double.parseDouble(n.asString().replace(",", "."));
                    if (d > 0) {
                        return BigDecimal.valueOf(d).stripTrailingZeros();
                    }
                } catch (NumberFormatException ignorada) {
                    // não é número
                }
            }
        }
        return null;
    }

    private static LocalDate data(String texto) {
        if (texto == null || texto.length() < 10) {
            return null;
        }
        try {
            return LocalDate.parse(texto.substring(0, 10));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String meta(String html, String nome) {
        if (html == null) {
            return "";
        }
        Matcher m = META.matcher(html);
        while (m.find()) {
            if (m.group(1).equalsIgnoreCase(nome)) {
                return HtmlTexto.decodificar(m.group(2)).trim();
            }
        }
        m = META_INVERTIDA.matcher(html);
        while (m.find()) {
            if (m.group(2).equalsIgnoreCase(nome)) {
                return HtmlTexto.decodificar(m.group(1)).trim();
            }
        }
        return "";
    }

    private static String texto(JsonNode no) {
        return no != null && no.isString() ? no.asString().trim() : "";
    }

    private static String vazioParaNulo(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
