package br.com.degrau.vaga;

import br.com.degrau.common.Rotulado;

/** Tipo de contratação. Inclui o código usado pelo Google Vagas (schema.org). */
public enum Contrato implements Rotulado {
    ESTAGIO("Estágio", "INTERN"),
    CLT("CLT", "FULL_TIME"),
    PJ("PJ", "CONTRACTOR"),
    APRENDIZ("Aprendiz", "PART_TIME"),
    TEMPORARIO("Temporário", "TEMPORARY");

    private final String rotulo;
    private final String schemaOrg;

    Contrato(String rotulo, String schemaOrg) {
        this.rotulo = rotulo;
        this.schemaOrg = schemaOrg;
    }

    @Override
    public String getRotulo() {
        return rotulo;
    }

    public String getSchemaOrg() {
        return schemaOrg;
    }
}
