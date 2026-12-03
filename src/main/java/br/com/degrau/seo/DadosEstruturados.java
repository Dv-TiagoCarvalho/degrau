package br.com.degrau.seo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Dados estruturados (schema.org) que o Google lê: JobPosting, BreadcrumbList, Organization e WebSite. */
public final class DadosEstruturados {

    private DadosEstruturados() {
    }

    /**
     * JobPosting conforme o guia do Google: só na página da vaga, com o mesmo conteúdo que o usuário lê.
     * directApply fica de fora porque a candidatura pede cadastro (o Google só aceita true sem etapas extras).
     */
    public static Map<String, Object> jobPosting(VagaSeo v, String urlBase) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("@context", "https://schema.org/");
        d.put("@type", "JobPosting");
        d.put("title", v.titulo());
        d.put("description", descricaoHtml(v));
        d.put("datePosted", Formatos.iso(v.criadaEm()));
        d.put("validThrough", Formatos.iso(v.expiraEm()));
        d.put("employmentType", v.contratoSchema());
        d.put("url", urlBase + v.caminho());

        Map<String, Object> identificador = new LinkedHashMap<>();
        identificador.put("@type", "PropertyValue");
        identificador.put("name", v.empresaNome());
        identificador.put("value", String.valueOf(v.id()));
        d.put("identifier", identificador);

        Map<String, Object> empresa = new LinkedHashMap<>();
        empresa.put("@type", "Organization");
        empresa.put("name", v.empresaNome());
        empresa.put("sameAs", vazioParaNull(v.empresaSite()));
        empresa.put("logo", vazioParaNull(v.empresaLogo()));
        d.put("hiringOrganization", empresa);

        if (v.remota()) {
            // TELECOMMUTE só para vaga 100% remota; o país diz de onde a pessoa pode trabalhar
            d.put("jobLocationType", "TELECOMMUTE");
            d.put("applicantLocationRequirements", Map.of("@type", "Country", "name", "BR"));
        } else {
            Map<String, Object> endereco = new LinkedHashMap<>();
            endereco.put("@type", "PostalAddress");
            endereco.put("addressLocality", vazioParaNull(v.cidade()));
            endereco.put("addressRegion", vazioParaNull(v.estado()));
            endereco.put("addressCountry", "BR");
            Map<String, Object> lugar = new LinkedHashMap<>();
            lugar.put("@type", "Place");
            lugar.put("address", endereco);
            d.put("jobLocation", lugar);
        }

        if (v.salarioMin() != null || v.salarioMax() != null) {
            Map<String, Object> valor = new LinkedHashMap<>();
            valor.put("@type", "QuantitativeValue");
            if (v.salarioMin() != null && v.salarioMax() != null && v.salarioMin().compareTo(v.salarioMax()) != 0) {
                valor.put("minValue", v.salarioMin());
                valor.put("maxValue", v.salarioMax());
            } else {
                valor.put("value", v.salarioMin() != null ? v.salarioMin() : v.salarioMax());
            }
            valor.put("unitText", "MONTH");
            Map<String, Object> salario = new LinkedHashMap<>();
            salario.put("@type", "MonetaryAmount");
            salario.put("currency", "BRL");
            salario.put("value", valor);
            d.put("baseSalary", salario);
        }
        return d;
    }

    public static Map<String, Object> trilha(List<ItemTrilha> itens, String urlBase, String caminhoAtual) {
        List<Object> lista = new ArrayList<>();
        for (int i = 0; i < itens.size(); i++) {
            ItemTrilha item = itens.get(i);
            Map<String, Object> el = new LinkedHashMap<>();
            el.put("@type", "ListItem");
            el.put("position", i + 1);
            el.put("name", item.nome());
            el.put("item", urlBase + (item.caminho() != null ? item.caminho() : caminhoAtual));
            lista.add(el);
        }
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("@context", "https://schema.org");
        d.put("@type", "BreadcrumbList");
        d.put("itemListElement", lista);
        return d;
    }

    public static Map<String, Object> organizacao(String marca, String urlBase) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("@context", "https://schema.org");
        d.put("@type", "Organization");
        d.put("name", marca);
        d.put("url", urlBase + "/");
        d.put("logo", urlBase + "/img/logo.png");
        return d;
    }

    public static Map<String, Object> site(String marca, String urlBase) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("@context", "https://schema.org");
        d.put("@type", "WebSite");
        d.put("name", marca);
        d.put("url", urlBase + "/");
        d.put("inLanguage", "pt-BR");
        return d;
    }

    static String descricaoHtml(VagaSeo v) {
        StringBuilder sb = new StringBuilder("<p>").append(Html.comQuebras(v.descricao())).append("</p>");
        if (v.requisitos() != null && !v.requisitos().isBlank()) {
            sb.append("<p><strong>Requisitos</strong></p><p>").append(Html.comQuebras(v.requisitos())).append("</p>");
        }
        if (v.beneficios() != null && !v.beneficios().isBlank()) {
            sb.append("<p><strong>Benefícios</strong></p><p>").append(Html.comQuebras(v.beneficios())).append("</p>");
        }
        if (v.remota()) {
            sb.append("<p>Vaga 100% remota, para pessoas no Brasil.</p>");
        }
        return sb.toString();
    }

    private static String vazioParaNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
