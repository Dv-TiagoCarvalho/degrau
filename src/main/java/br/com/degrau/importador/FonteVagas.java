package br.com.degrau.importador;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Página de carreiras de uma empresa que o importador consulta todo dia. */
@Entity
@Table(name = "fontes_vagas")
public class FonteVagas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_nome", nullable = false, length = 120)
    private String empresaNome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoFonte tipo;

    @Column(nullable = false, length = 120)
    private String identificador;

    @Column(name = "somente_brasil", nullable = false)
    private boolean somenteBrasil = true;

    @Column(nullable = false)
    private boolean ativa = true;

    @Column(name = "ultima_execucao")
    private LocalDateTime ultimaExecucao;

    @Column(name = "ultimo_resultado", length = 300)
    private String ultimoResultado;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected FonteVagas() {
    }

    public FonteVagas(String empresaNome, TipoFonte tipo, String identificador, boolean somenteBrasil) {
        this.empresaNome = empresaNome;
        this.tipo = tipo;
        this.identificador = identificador;
        this.somenteBrasil = somenteBrasil;
        this.criadaEm = LocalDateTime.now();
    }

    public void registrarExecucao(String resultado) {
        this.ultimaExecucao = LocalDateTime.now();
        this.ultimoResultado = resultado.length() > 300 ? resultado.substring(0, 297) + "..." : resultado;
    }

    public Long getId() {
        return id;
    }

    public String getEmpresaNome() {
        return empresaNome;
    }

    public void setEmpresaNome(String empresaNome) {
        this.empresaNome = empresaNome;
    }

    public TipoFonte getTipo() {
        return tipo;
    }

    public String getIdentificador() {
        return identificador;
    }

    public boolean isSomenteBrasil() {
        return somenteBrasil;
    }

    public void setSomenteBrasil(boolean somenteBrasil) {
        this.somenteBrasil = somenteBrasil;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public void setAtiva(boolean ativa) {
        this.ativa = ativa;
    }

    public LocalDateTime getUltimaExecucao() {
        return ultimaExecucao;
    }

    public String getUltimoResultado() {
        return ultimoResultado;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }
}
