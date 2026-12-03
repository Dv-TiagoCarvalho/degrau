package br.com.degrau.vaga;

import br.com.degrau.common.Textos;
import br.com.degrau.empresa.EmpresaDtos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class VagaDtos {

    private VagaDtos() {
    }

    /** Cartão de vaga nas listagens públicas. */
    public record Resumo(
            Long id,
            String url,
            String titulo,
            String empresaNome,
            String empresaLogo,
            boolean empresaVerificada,
            Area area,
            Nivel nivel,
            Modelo modelo,
            Contrato contrato,
            String cidade,
            String estado,
            BigDecimal salarioMin,
            BigDecimal salarioMax,
            List<String> tecnologias,
            boolean destaque,
            boolean externa,
            LocalDateTime criadaEm) {

        public static Resumo de(Vaga v, LocalDateTime agora) {
            boolean verificada = v.getEmpresa() != null && v.getEmpresa().isVerificada();
            String logo = v.getEmpresa() != null ? v.getEmpresa().getLogoUrl() : null;
            return new Resumo(v.getId(), v.getCaminho(), v.getTitulo(), v.getEmpresaNome(), logo, verificada,
                    v.getArea(), v.getNivel(),
                    v.getModelo(), v.getContrato(), v.getCidade(), v.getEstado(), v.getSalarioMin(),
                    v.getSalarioMax(), Textos.listaTags(v.getTecnologias()), v.isDestaqueAtivo(agora),
                    v.isExterna(), v.getCriadaEm());
        }
    }

    /** Página completa da vaga. */
    public record Detalhe(
            Long id,
            String url,
            String titulo,
            String empresaNome,
            EmpresaDtos.Publica empresa,
            Area area,
            Nivel nivel,
            Modelo modelo,
            Contrato contrato,
            String cidade,
            String estado,
            BigDecimal salarioMin,
            BigDecimal salarioMax,
            List<String> tecnologias,
            String descricao,
            String requisitos,
            String beneficios,
            String linkExterno,
            boolean destaque,
            boolean externa,
            boolean publica,
            boolean jaCandidatou,
            LocalDateTime criadaEm,
            LocalDateTime expiraEm) {

        public static Detalhe de(Vaga v, LocalDateTime agora, boolean jaCandidatou) {
            EmpresaDtos.Publica empresa = v.getEmpresa() == null ? null : EmpresaDtos.Publica.de(v.getEmpresa());
            return new Detalhe(v.getId(), v.getCaminho(), v.getTitulo(), v.getEmpresaNome(), empresa, v.getArea(),
                    v.getNivel(),
                    v.getModelo(), v.getContrato(), v.getCidade(), v.getEstado(), v.getSalarioMin(),
                    v.getSalarioMax(), Textos.listaTags(v.getTecnologias()), v.getDescricao(), v.getRequisitos(),
                    v.getBeneficios(), v.getLinkExterno(), v.isDestaqueAtivo(agora), v.isExterna(), v.isPublica(agora),
                    jaCandidatou,
                    v.getCriadaEm(), v.getExpiraEm());
        }
    }

    /** Linha da tabela "Minhas vagas" (empresa) e da moderação (admin). */
    public record Gestao(
            Long id,
            String url,
            String titulo,
            String empresaNome,
            Area area,
            Nivel nivel,
            Modelo modelo,
            String cidade,
            String estado,
            StatusVaga status,
            boolean publica,
            boolean destaque,
            LocalDateTime destaqueAte,
            int visualizacoes,
            int cliques,
            long candidaturas,
            long candidaturasNovas,
            boolean externa,
            boolean curada,
            LocalDateTime criadaEm,
            LocalDateTime expiraEm) {

        public static Gestao de(Vaga v, LocalDateTime agora, long candidaturas, long novas) {
            return new Gestao(v.getId(), v.getCaminho(), v.getTitulo(), v.getEmpresaNome(), v.getArea(), v.getNivel(),
                    v.getModelo(),
                    v.getCidade(), v.getEstado(), v.getStatus(), v.isPublica(agora), v.isDestaqueAtivo(agora),
                    v.getDestaqueAte(), v.getVisualizacoes(), v.getCliques(), candidaturas, novas, v.isExterna(),
                    v.getEmpresa() == null, v.getCriadaEm(), v.getExpiraEm());
        }
    }

    /** Dados para preencher o formulário de edição. */
    public record Edicao(
            Long id,
            String titulo,
            String descricao,
            String requisitos,
            String beneficios,
            Area area,
            Nivel nivel,
            Modelo modelo,
            Contrato contrato,
            String cidade,
            String estado,
            BigDecimal salarioMin,
            BigDecimal salarioMax,
            String tecnologias,
            String linkExterno,
            String empresaNome,
            StatusVaga status) {

        public static Edicao de(Vaga v) {
            return new Edicao(v.getId(), v.getTitulo(), v.getDescricao(), v.getRequisitos(), v.getBeneficios(),
                    v.getArea(), v.getNivel(), v.getModelo(), v.getContrato(), v.getCidade(), v.getEstado(),
                    v.getSalarioMin(), v.getSalarioMax(), v.getTecnologias(), v.getLinkExterno(),
                    v.getEmpresaNome(), v.getStatus());
        }
    }

    public record Salvar(
            @NotBlank(message = "Informe o título da vaga.") @Size(max = 140, message = "Título muito longo.")
            String titulo,
            @NotBlank(message = "Descreva a vaga.") @Size(max = 10000, message = "Descrição muito longa.")
            String descricao,
            @Size(max = 5000, message = "Requisitos muito longos.") String requisitos,
            @Size(max = 3000, message = "Benefícios muito longos.") String beneficios,
            @NotNull(message = "Escolha a área.") Area area,
            @NotNull(message = "Escolha o nível.") Nivel nivel,
            @NotNull(message = "Escolha o modelo de trabalho.") Modelo modelo,
            @NotNull(message = "Escolha o tipo de contrato.") Contrato contrato,
            @Size(max = 80, message = "Cidade muito longa.") String cidade,
            @Size(max = 2, message = "Use a sigla do estado.") String estado,
            @PositiveOrZero(message = "Salário inválido.") BigDecimal salarioMin,
            @PositiveOrZero(message = "Salário inválido.") BigDecimal salarioMax,
            @Size(max = 600, message = "Lista de tecnologias muito longa.") String tecnologias,
            @Size(max = 500, message = "Link muito longo.") String linkExterno,
            @Size(max = 120, message = "Nome da empresa muito longo.") String empresaNome) {
    }

    public record AlterarStatus(@NotNull(message = "Informe a situação.") StatusVaga status) {
    }

    public record AreaTotal(Area area, String nome, long total) {
    }

    public record Estatisticas(long vagasAtivas, List<AreaTotal> areas) {
    }
}
