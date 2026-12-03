package br.com.degrau.config;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configurações da plataforma (seção "app" do application.yml). */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String nome,
        String urlBase,
        String verificacaoGoogle,
        boolean dadosDemo,
        Jwt jwt,
        Admin admin,
        Vagas vagas,
        Email email,
        Pagamento pagamento,
        Importador importador) {

    public record Jwt(String segredo, int expiracaoHoras) {
    }

    public record Admin(String email, String senha) {
    }

    public record Vagas(int diasValidade) {
    }

    public record Email(String remetente) {
    }

    public record Pagamento(String mercadoPagoToken, List<Plano> planos) {

        public Optional<Plano> plano(String codigo) {
            return planos.stream().filter(p -> p.codigo().equalsIgnoreCase(codigo)).findFirst();
        }
    }

    /**
     * Importador de vagas: liga/desliga a busca diária, se as vagas completas já entram no ar sem revisão e quais
     * páginas de carreira são cadastradas sozinhas na primeira vez que o sistema sobe (banco vazio).
     */
    public record Importador(boolean ativo, boolean publicarAutomatico, List<FonteInicial> fontesIniciais) {

        public List<FonteInicial> fontesIniciais() {
            return fontesIniciais == null ? List.of() : fontesIniciais;
        }
    }

    /** tipo: GREENHOUSE ou LEVER; identificador: o nome no endereço da página de vagas. */
    public record FonteInicial(String empresa, String tipo, String identificador) {
    }

    public record Plano(String codigo, String nome, int dias, BigDecimal valor) {
    }

    /** URL pública do site, sem barra no final. */
    public String url() {
        return urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
    }
}
