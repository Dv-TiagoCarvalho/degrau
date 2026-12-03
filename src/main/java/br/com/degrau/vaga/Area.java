package br.com.degrau.vaga;

import br.com.degrau.common.Rotulado;

/** Áreas de atuação. A plataforma já nasce multi-área; o lançamento foca em Tecnologia. */
public enum Area implements Rotulado {
    TECNOLOGIA("Tecnologia e Desenvolvimento"),
    DADOS("Dados e Inteligência Artificial"),
    DESIGN("Design e UX"),
    PRODUTO("Produto e Projetos"),
    MARKETING("Marketing e Comunicação"),
    VENDAS("Vendas e Comercial"),
    ATENDIMENTO("Atendimento e Suporte"),
    ADMINISTRATIVO("Administrativo"),
    FINANCEIRO("Financeiro e Contábil"),
    RH("Recursos Humanos"),
    ENGENHARIA("Engenharia"),
    SAUDE("Saúde"),
    EDUCACAO("Educação"),
    JURIDICO("Jurídico"),
    LOGISTICA("Logística e Operações"),
    OUTRAS("Outras áreas");

    private final String rotulo;

    Area(String rotulo) {
        this.rotulo = rotulo;
    }

    @Override
    public String getRotulo() {
        return rotulo;
    }
}
