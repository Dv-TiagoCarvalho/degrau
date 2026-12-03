package br.com.degrau.common;

import java.util.Arrays;
import java.util.List;

/** Enum com um nome legível para exibir no site. */
public interface Rotulado {

    String getRotulo();

    static <E extends Enum<E> & Rotulado> List<Opcao> opcoes(Class<E> tipo) {
        return Arrays.stream(tipo.getEnumConstants())
                .map(e -> new Opcao(e.name(), e.getRotulo()))
                .toList();
    }
}
