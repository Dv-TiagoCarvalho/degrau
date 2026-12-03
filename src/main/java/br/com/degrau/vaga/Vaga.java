package br.com.degrau.vaga;

import br.com.degrau.empresa.Empresa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "vagas")
public class Vaga {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @Column(length = 200)
    private String slug;

    @Column(name = "empresa_nome", nullable = false, length = 120)
    private String empresaNome;

    @Column(nullable = false, length = 140)
    private String titulo;

    @Column(nullable = false)
    private String descricao;

    @Column
    private String requisitos;

    @Column
    private String beneficios;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Area area;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Nivel nivel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Modelo modelo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Contrato contrato;

    @Column(length = 80)
    private String cidade;

    @Column(length = 2)
    private String estado;

    @Column(name = "salario_min")
    private BigDecimal salarioMin;

    @Column(name = "salario_max")
    private BigDecimal salarioMax;

    @Column(length = 300)
    private String tecnologias;

    @Column(name = "link_externo", length = 500)
    private String linkExterno;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusVaga status = StatusVaga.ATIVA;

    @Column(name = "destaque_ate")
    private LocalDateTime destaqueAte;

    @Column(nullable = false)
    private int visualizacoes;

    @Column(nullable = false)
    private int cliques;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    @Column(name = "atualizada_em", nullable = false)
    private LocalDateTime atualizadaEm;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    protected Vaga() {
    }

    /** Vaga publicada por uma empresa cadastrada (empresa pode ser null em vagas curadas pelo admin). */
    public Vaga(Empresa empresa, String empresaNome, int diasValidade) {
        this.empresa = empresa;
        this.empresaNome = empresaNome;
        this.criadaEm = LocalDateTime.now();
        this.atualizadaEm = this.criadaEm;
        this.expiraEm = this.criadaEm.plusDays(diasValidade);
    }

    /** Endereço público da vaga: /vaga/estagio-java-belo-horizonte-12. */
    public String getCaminho() {
        return "/vaga/" + (slug == null || slug.isBlank() ? "" : slug + "-") + id;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public boolean isDestaqueAtivo(LocalDateTime agora) {
        return destaqueAte != null && destaqueAte.isAfter(agora);
    }

    public boolean isPublica(LocalDateTime agora) {
        return status == StatusVaga.ATIVA && expiraEm.isAfter(agora);
    }

    /** Vaga cuja candidatura acontece no site da empresa (link externo). */
    public boolean isExterna() {
        return linkExterno != null && !linkExterno.isBlank();
    }

    /** Soma dias de destaque a partir de agora (ou do fim do destaque atual, se ainda estiver ativo). */
    public void estenderDestaque(int dias, LocalDateTime agora) {
        LocalDateTime base = isDestaqueAtivo(agora) ? destaqueAte : agora;
        this.destaqueAte = base.plusDays(dias);
    }

    public boolean pertenceA(Long empresaId) {
        return empresa != null && empresa.getId().equals(empresaId);
    }

    public Long getId() {
        return id;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public String getEmpresaNome() {
        return empresaNome;
    }

    public void setEmpresaNome(String empresaNome) {
        this.empresaNome = empresaNome;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getRequisitos() {
        return requisitos;
    }

    public void setRequisitos(String requisitos) {
        this.requisitos = requisitos;
    }

    public String getBeneficios() {
        return beneficios;
    }

    public void setBeneficios(String beneficios) {
        this.beneficios = beneficios;
    }

    public Area getArea() {
        return area;
    }

    public void setArea(Area area) {
        this.area = area;
    }

    public Nivel getNivel() {
        return nivel;
    }

    public void setNivel(Nivel nivel) {
        this.nivel = nivel;
    }

    public Modelo getModelo() {
        return modelo;
    }

    public void setModelo(Modelo modelo) {
        this.modelo = modelo;
    }

    public Contrato getContrato() {
        return contrato;
    }

    public void setContrato(Contrato contrato) {
        this.contrato = contrato;
    }

    public String getCidade() {
        return cidade;
    }

    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public BigDecimal getSalarioMin() {
        return salarioMin;
    }

    public void setSalarioMin(BigDecimal salarioMin) {
        this.salarioMin = salarioMin;
    }

    public BigDecimal getSalarioMax() {
        return salarioMax;
    }

    public void setSalarioMax(BigDecimal salarioMax) {
        this.salarioMax = salarioMax;
    }

    public String getTecnologias() {
        return tecnologias;
    }

    public void setTecnologias(String tecnologias) {
        this.tecnologias = tecnologias;
    }

    public String getLinkExterno() {
        return linkExterno;
    }

    public void setLinkExterno(String linkExterno) {
        this.linkExterno = linkExterno;
    }

    public StatusVaga getStatus() {
        return status;
    }

    public void setStatus(StatusVaga status) {
        this.status = status;
    }

    public LocalDateTime getDestaqueAte() {
        return destaqueAte;
    }

    public void setDestaqueAte(LocalDateTime destaqueAte) {
        this.destaqueAte = destaqueAte;
    }

    public int getVisualizacoes() {
        return visualizacoes;
    }

    public void setVisualizacoes(int visualizacoes) {
        this.visualizacoes = visualizacoes;
    }

    public int getCliques() {
        return cliques;
    }

    public void setCliques(int cliques) {
        this.cliques = cliques;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }

    public LocalDateTime getAtualizadaEm() {
        return atualizadaEm;
    }

    public void setAtualizadaEm(LocalDateTime atualizadaEm) {
        this.atualizadaEm = atualizadaEm;
    }

    public LocalDateTime getExpiraEm() {
        return expiraEm;
    }

    public void setExpiraEm(LocalDateTime expiraEm) {
        this.expiraEm = expiraEm;
    }
}
