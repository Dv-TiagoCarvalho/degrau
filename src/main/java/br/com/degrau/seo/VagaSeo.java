package br.com.degrau.seo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Dados de uma vaga para montar a página e os dados estruturados (sem depender do banco). */
public record VagaSeo(
        long id,
        String caminho,
        String titulo,
        String empresaNome,
        String empresaSite,
        String empresaLogo,
        boolean empresaVerificada,
        String empresaDescricao,
        String empresaCaminho,
        String area,
        String areaNome,
        String nivel,
        String nivelNome,
        String modelo,
        String modeloNome,
        String contrato,
        String contratoNome,
        String contratoSchema,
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
        LocalDateTime criadaEm,
        LocalDateTime atualizadaEm,
        LocalDateTime expiraEm) {

    public boolean remota() {
        return "REMOTO".equals(modelo);
    }

    public boolean externa() {
        return linkExterno != null && !linkExterno.isBlank();
    }

    public String local() {
        if (remota() && (cidade == null || cidade.isBlank())) {
            return "Todo o Brasil";
        }
        StringBuilder sb = new StringBuilder();
        if (cidade != null) {
            sb.append(cidade);
        }
        if (estado != null) {
            sb.append(sb.length() > 0 ? ", " : "").append(estado);
        }
        return sb.toString();
    }

    public String salarioTexto() {
        return Formatos.salario(contrato, salarioMin, salarioMax);
    }
}
