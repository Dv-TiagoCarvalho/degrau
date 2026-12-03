package br.com.degrau.importador;

import br.com.degrau.common.Rotulado;

/** Sistemas de recrutamento com API pública de vagas (feita para sites de vagas e páginas de carreira). */
public enum TipoFonte implements Rotulado {
    GREENHOUSE("Greenhouse", "https://boards.greenhouse.io/"),
    LEVER("Lever", "https://jobs.lever.co/");

    private final String rotulo;
    private final String paginaBase;

    TipoFonte(String rotulo, String paginaBase) {
        this.rotulo = rotulo;
        this.paginaBase = paginaBase;
    }

    @Override
    public String getRotulo() {
        return rotulo;
    }

    /** Página de carreiras pública da empresa nesse sistema. */
    public String pagina(String identificador) {
        return paginaBase + identificador;
    }
}
