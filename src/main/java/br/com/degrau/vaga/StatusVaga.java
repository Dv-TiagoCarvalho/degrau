package br.com.degrau.vaga;

import br.com.degrau.common.Rotulado;

/** Situação de uma vaga. */
public enum StatusVaga implements Rotulado {
    ATIVA("Ativa"),
    PAUSADA("Pausada"),
    ENCERRADA("Encerrada"),
    REMOVIDA("Removida pela moderação");

    private final String rotulo;

    StatusVaga(String rotulo) {
        this.rotulo = rotulo;
    }

    @Override
    public String getRotulo() {
        return rotulo;
    }
}
