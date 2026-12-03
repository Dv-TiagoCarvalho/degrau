package br.com.degrau.vaga;

import br.com.degrau.common.Rotulado;

/** Modelo de trabalho. */
public enum Modelo implements Rotulado {
    REMOTO("Remoto"),
    HIBRIDO("Híbrido"),
    PRESENCIAL("Presencial");

    private final String rotulo;

    Modelo(String rotulo) {
        this.rotulo = rotulo;
    }

    @Override
    public String getRotulo() {
        return rotulo;
    }
}
