package br.com.degrau.importador;

import br.com.degrau.common.Rotulado;

/** Situação de uma vaga trazida pelo importador. */
public enum StatusImportacao implements Rotulado {
    PENDENTE("Aguardando revisão"),
    PUBLICADA("Publicada"),
    IGNORADA("Ignorada"),
    ENCERRADA("Encerrada na origem");

    private final String rotulo;

    StatusImportacao(String rotulo) {
        this.rotulo = rotulo;
    }

    @Override
    public String getRotulo() {
        return rotulo;
    }
}
