package br.com.degrau.candidato;

import java.time.LocalDateTime;

public record CurriculoInfo(String nomeArquivo, Integer tamanho, LocalDateTime enviadoEm) {
}
