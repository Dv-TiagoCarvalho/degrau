package br.com.degrau.empresa;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class EmpresaDtos {

    private EmpresaDtos() {
    }

    public record Perfil(
            Long id,
            String nome,
            String responsavel,
            String email,
            String cnpj,
            String site,
            String descricao,
            String cidade,
            String estado,
            String tamanho,
            String segmento,
            String logoUrl,
            boolean verificada) {

        public static Perfil de(Empresa e) {
            return new Perfil(e.getId(), e.getNome(), e.getUsuario().getNome(), e.getUsuario().getEmail(),
                    e.getCnpj(), e.getSite(), e.getDescricao(), e.getCidade(), e.getEstado(), e.getTamanho(),
                    e.getSegmento(), e.getLogoUrl(), e.isVerificada());
        }
    }

    /** Dados públicos da empresa exibidos na página da vaga. */
    public record Publica(
            Long id,
            String nome,
            String site,
            String descricao,
            String cidade,
            String estado,
            String tamanho,
            String segmento,
            String logoUrl,
            boolean verificada) {

        public static Publica de(Empresa e) {
            return new Publica(e.getId(), e.getNome(), e.getSite(), e.getDescricao(), e.getCidade(), e.getEstado(),
                    e.getTamanho(), e.getSegmento(), e.getLogoUrl(), e.isVerificada());
        }
    }

    public record AtualizarPerfil(
            @NotBlank(message = "Informe o nome da empresa.") @Size(max = 120, message = "Nome muito longo.")
            String nome,
            @NotBlank(message = "Informe o nome do responsável.") @Size(max = 120, message = "Nome muito longo.")
            String responsavel,
            @Size(max = 18, message = "CNPJ inválido.") String cnpj,
            @Size(max = 200, message = "Link muito longo.") String site,
            @Size(max = 3000, message = "A descrição deve ter até 3000 caracteres.") String descricao,
            @Size(max = 80, message = "Cidade muito longa.") String cidade,
            @Size(max = 2, message = "Use a sigla do estado.") String estado,
            @Size(max = 30, message = "Tamanho inválido.") String tamanho,
            @Size(max = 80, message = "Segmento muito longo.") String segmento,
            @Size(max = 500, message = "Link do logo muito longo.") String logoUrl) {
    }
}
