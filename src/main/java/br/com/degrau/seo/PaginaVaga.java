package br.com.degrau.seo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * HTML da página da vaga gerado no servidor: o Google recebe a vaga completa, sem depender de JavaScript.
 * A estrutura é a mesma que o front-end (vaga.js) desenha depois, para não haver "salto" visual.
 */
public final class PaginaVaga {

    private static final String ICONE_LOCAL = "<svg width=\"14\" height=\"14\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\"><path d=\"M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11Z\"/><circle cx=\"12\" cy=\"10\" r=\"2.5\"/></svg>";
    private static final String ICONE_VERIFICADA = "<svg width=\"15\" height=\"15\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\"><path d=\"M12 2 4 5v6c0 5 3.4 9.4 8 11 4.6-1.6 8-6 8-11V5Z\"/><path d=\"m9 12 2 2 4-4\"/></svg>";
    private static final String ICONE_EXTERNO = "<svg width=\"16\" height=\"16\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\"><path d=\"M14 4h6v6\"/><path d=\"M20 4 10 14\"/><path d=\"M19 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1h5\"/></svg>";

    private PaginaVaga() {
    }

    /** Caminho visível "Início › Vagas › Área › Vaga" (o último item é a página atual). */
    public static String trilha(List<ItemTrilha> itens) {
        StringBuilder sb = new StringBuilder("<nav class=\"trilha\" aria-label=\"Você está em\"><ol>");
        for (ItemTrilha item : itens) {
            if (item.caminho() == null) {
                sb.append("<li aria-current=\"page\">").append(Html.esc(item.nome())).append("</li>");
            } else {
                sb.append("<li><a href=\"").append(Html.esc(item.caminho())).append("\">")
                        .append(Html.esc(item.nome())).append("</a></li>");
            }
        }
        return sb.append("</ol></nav>").toString();
    }

    public static String logo(String nome, String logoUrl, int tamanho) {
        if (logoUrl != null && !logoUrl.isBlank()) {
            return "<img class=\"logo-empresa logo-imagem\" src=\"" + Html.link(logoUrl) + "\" alt=\"Logo da "
                    + Html.esc(nome) + "\" width=\"" + tamanho + "\" height=\"" + tamanho + "\" loading=\"lazy\">";
        }
        String[] cor = Formatos.corLogo(nome);
        return "<span class=\"logo-empresa\" style=\"background:" + cor[0] + ";color:" + cor[1] + ";width:" + tamanho
                + "px;height:" + tamanho + "px\" aria-hidden=\"true\">" + Html.esc(Formatos.iniciais(nome)) + "</span>";
    }

    /** Conteúdo completo de uma vaga aberta. */
    public static String conteudo(VagaSeo v, LocalDateTime agora) {
        StringBuilder meta = new StringBuilder();
        meta.append("<span>").append(Html.esc(v.nivelNome())).append("</span>");
        meta.append("<span>").append(Html.esc(v.modeloNome())).append("</span>");
        if (!v.contratoNome().equals(v.nivelNome())) {
            meta.append("<span>").append(Html.esc(v.contratoNome())).append("</span>");
        }
        meta.append("<span>").append(ICONE_LOCAL).append(Html.esc(v.local())).append("</span>");
        meta.append("<span>").append(Html.esc(Formatos.tempoAtras(v.criadaEm(), agora))).append("</span>");

        StringBuilder tags = new StringBuilder();
        if (v.tecnologias() != null && !v.tecnologias().isEmpty()) {
            tags.append("<div class=\"tags\">");
            for (String t : v.tecnologias()) {
                tags.append("<span class=\"tag\">").append(Html.esc(t)).append("</span>");
            }
            tags.append("</div>");
        }

        String acao = v.externa()
                ? "<a class=\"botao botao-primario botao-grande botao-bloco\" href=\"" + Html.link(v.linkExterno())
                        + "\" target=\"_blank\" rel=\"noopener nofollow\">Candidatar no site da empresa " + ICONE_EXTERNO
                        + "</a><p class=\"nota\" style=\"margin-top:8px\">Você será levado ao site da empresa para concluir a candidatura.</p>"
                : "<a class=\"botao botao-primario botao-grande botao-bloco\" href=\"/cadastro.html?voltar="
                        + Html.esc(v.caminho()) + "\">Quero me candidatar</a><p class=\"nota\" style=\"margin-top:8px\">Crie sua conta grátis ou <a href=\"/entrar.html?voltar="
                        + Html.esc(v.caminho()) + "\">entre</a> para se candidatar.</p>";

        StringBuilder sobreEmpresa = new StringBuilder();
        if (v.empresaDescricao() != null && !v.empresaDescricao().isBlank()) {
            sobreEmpresa.append("<div class=\"cartao\" style=\"padding:clamp(20px,3vw,32px);display:flex;flex-direction:column;gap:10px\">")
                    .append("<h2 style=\"font-size:20px\">Sobre a ").append(Html.esc(v.empresaNome())).append("</h2>")
                    .append("<p class=\"texto-longo\">").append(Html.esc(v.empresaDescricao())).append("</p>");
            if (v.empresaSite() != null && !v.empresaSite().isBlank()) {
                sobreEmpresa.append("<a href=\"").append(Html.link(v.empresaSite()))
                        .append("\" target=\"_blank\" rel=\"noopener nofollow\">")
                        .append(Html.esc(v.empresaSite().replaceFirst("^https?://", ""))).append("</a>");
            }
            sobreEmpresa.append("</div>");
        }

        return "<div class=\"vaga-layout\">"
                + "<article class=\"vaga-principal\">"
                + "<div class=\"cartao\" style=\"padding:clamp(20px,3vw,32px);display:flex;flex-direction:column;gap:18px\">"
                + "<div style=\"display:flex;gap:14px;align-items:center;flex-wrap:wrap\">"
                + logo(v.empresaNome(), v.empresaLogo(), 56)
                + "<div style=\"display:flex;flex-direction:column;gap:2px\"><span style=\"font-weight:600\">"
                + Html.esc(v.empresaNome()) + "</span>"
                + (v.empresaVerificada() ? "<span class=\"verificada\">" + ICONE_VERIFICADA + "Empresa verificada</span>" : "")
                + "</div>"
                + (v.destaque() ? "<span class=\"selo selo-destaque\" style=\"margin-left:auto\">Destaque</span>" : "")
                + "</div>"
                + "<h1 class=\"vaga-titulo\">" + Html.esc(v.titulo()) + "</h1>"
                + "<div class=\"meta\" style=\"font-size:14px\">" + meta + "</div>"
                + tags
                + "</div>"
                + "<div class=\"cartao\" style=\"padding:clamp(20px,3vw,32px);display:flex;flex-direction:column;gap:28px\">"
                + secao("Sobre a vaga", v.descricao())
                + secao("Requisitos", v.requisitos())
                + secao("Benefícios", v.beneficios())
                + "</div>"
                + sobreEmpresa
                + "</article>"
                + "<aside class=\"vaga-lateral\"><div class=\"cartao\" style=\"display:flex;flex-direction:column;gap:16px\">"
                + "<div><span style=\"font-size:13px;color:var(--suave)\">Remuneração</span>"
                + "<div style=\"font-family:var(--fonte-titulo);font-size:26px;font-weight:700;letter-spacing:-0.02em\">"
                + Html.esc(v.salarioTexto()) + "</div></div>"
                + "<div id=\"acao-candidatura\">" + acao + "</div>"
                + "<ul class=\"ficha\">"
                + linhaFicha("Nível", v.nivelNome())
                + linhaFicha("Contrato", v.contratoNome())
                + linhaFicha("Modelo", v.modeloNome())
                + linhaFicha("Área", v.areaNome())
                + linhaFicha("Aberta até", Formatos.data(v.expiraEm()))
                + "</ul></div></aside>"
                + "</div>";
    }

    /** Vaga encerrada: sem JobPosting, com aviso claro e caminho para outras vagas. */
    public static String encerrada(VagaSeo v, String caminhoMaisVagas, String textoMaisVagas) {
        return "<div class=\"vazio\" style=\"margin:24px 0 72px\">"
                + "<strong>Esta vaga foi encerrada.</strong>"
                + "<span>" + Html.esc(v.titulo()) + " · " + Html.esc(v.empresaNome()) + "</span>"
                + "<span>Ela não está mais recebendo candidaturas.</span>"
                + "<div class=\"acoes-form\" style=\"justify-content:center\">"
                + "<a class=\"botao botao-primario\" href=\"" + Html.esc(caminhoMaisVagas) + "\">" + Html.esc(textoMaisVagas) + "</a>"
                + "<a class=\"botao botao-secundario\" href=\"/vagas\">Todas as vagas</a>"
                + "</div></div>";
    }

    private static String secao(String titulo, String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }
        return "<div class=\"bloco-texto\"><h2>" + Html.esc(titulo) + "</h2><div class=\"texto-longo\">"
                + Html.esc(texto) + "</div></div>";
    }

    private static String linhaFicha(String rotulo, String valor) {
        return "<li><span>" + Html.esc(rotulo) + "</span><span>" + Html.esc(valor) + "</span></li>";
    }
}
