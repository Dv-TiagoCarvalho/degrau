package br.com.degrau.candidatura;

import br.com.degrau.common.Rotulado;

/** Etapas de uma candidatura, visíveis para o candidato. */
public enum StatusCandidatura implements Rotulado {
    ENVIADA("Enviada"),
    EM_ANALISE("Em análise"),
    ENTREVISTA("Entrevista"),
    APROVADA("Aprovada"),
    NAO_SELECIONADA("Não selecionada");

    private final String rotulo;

    StatusCandidatura(String rotulo) {
        this.rotulo = rotulo;
    }

    @Override
    public String getRotulo() {
        return rotulo;
    }
}
