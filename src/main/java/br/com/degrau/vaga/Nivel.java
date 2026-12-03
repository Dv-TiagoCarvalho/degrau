package br.com.degrau.vaga;

import br.com.degrau.common.Rotulado;

/** Níveis de início de carreira atendidos pela plataforma. */
public enum Nivel implements Rotulado {
    ESTAGIO("Estágio"),
    APRENDIZ("Jovem Aprendiz"),
    TRAINEE("Trainee"),
    JUNIOR("Júnior");

    private final String rotulo;

    Nivel(String rotulo) {
        this.rotulo = rotulo;
    }

    @Override
    public String getRotulo() {
        return rotulo;
    }
}
