package br.com.degrau.importador;

/**
 * Vaga como veio da página de carreiras, antes de classificar.
 *
 * @param dicaModelo     modelo de trabalho informado pela origem (Lever: remote/hybrid/onsite), pode ser null
 * @param departamento   time ou departamento, ajuda a descobrir a área
 * @param compromisso    tipo de contratação informado (Full-time, Contractor...), pode ser null
 */
public record VagaExterna(String externoId, String titulo, String local, String descricaoHtml, String link,
        String dicaModelo, String departamento, String compromisso) {
}
