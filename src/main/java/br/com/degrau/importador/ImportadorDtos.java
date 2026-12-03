package br.com.degrau.importador;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class ImportadorDtos {

    private ImportadorDtos() {
    }

    public record SalvarFonte(
            @NotBlank(message = "Informe o nome da empresa.") @Size(max = 120, message = "Nome muito longo.")
            String empresaNome,
            @NotNull(message = "Escolha o sistema (Greenhouse ou Lever).") TipoFonte tipo,
            @NotBlank(message = "Informe o identificador ou o endereço da página de vagas.") @Size(max = 300)
            String identificador,
            boolean somenteBrasil) {
    }

    public record AtualizarFonte(@Size(max = 120) String empresaNome, Boolean somenteBrasil, Boolean ativa) {
    }

    public record Fonte(Long id, String empresaNome, TipoFonte tipo, String identificador, String pagina,
            boolean somenteBrasil, boolean ativa, LocalDateTime ultimaExecucao, String ultimoResultado,
            long pendentes, long publicadas) {

        static Fonte de(FonteVagas f, long pendentes, long publicadas) {
            return new Fonte(f.getId(), f.getEmpresaNome(), f.getTipo(), f.getIdentificador(),
                    f.getTipo().pagina(f.getIdentificador()), f.isSomenteBrasil(), f.isAtiva(), f.getUltimaExecucao(),
                    f.getUltimoResultado(), pendentes, publicadas);
        }
    }

    public record Execucao(Long fonteId, String empresaNome, int encontradas, int relevantes, int novas,
            int encerradas, String resumo) {
    }

    public record ItemFila(Long id, String empresaNome, String titulo, String localTexto, String link, String area,
            String nivel, String modelo, String contrato, String cidade, String estado, String tecnologias,
            String resumo, boolean completa, LocalDateTime criadaEm) {

        static ItemFila de(VagaImportada v) {
            String d = v.getDescricao();
            String resumo = d.length() > 280 ? d.substring(0, 280).trim() + "…" : d;
            return new ItemFila(v.getId(), v.getFonte().getEmpresaNome(), v.getTitulo(), v.getLocalTexto(), v.getLink(),
                    v.getArea().name(), v.getNivel().name(), v.getModelo().name(), v.getContrato().name(),
                    v.getCidade(), v.getEstado(), v.getTecnologias(), resumo, v.isCompleta(), v.getCriadaEm());
        }
    }

    public record Publicada(Long id, Long vagaId) {
    }
}
