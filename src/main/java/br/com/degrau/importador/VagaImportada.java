package br.com.degrau.importador;

import br.com.degrau.vaga.Area;
import br.com.degrau.vaga.Contrato;
import br.com.degrau.vaga.Modelo;
import br.com.degrau.vaga.Nivel;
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
import java.time.LocalDateTime;

/** Vaga encontrada pelo importador: fica na fila até o admin publicar ou ignorar. */
@Entity
@Table(name = "vagas_importadas")
public class VagaImportada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fonte_id", nullable = false)
    private FonteVagas fonte;

    @Column(name = "externo_id", nullable = false, length = 120)
    private String externoId;

    @Column(nullable = false, length = 140)
    private String titulo;

    @Column(name = "local_texto", length = 200)
    private String localTexto;

    @Column(nullable = false)
    private String descricao;

    @Column(nullable = false, length = 500)
    private String link;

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

    @Column(length = 300)
    private String tecnologias;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusImportacao status = StatusImportacao.PENDENTE;

    @Column(name = "vaga_id")
    private Long vagaId;

    @Column(name = "vista_em", nullable = false)
    private LocalDateTime vistaEm;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected VagaImportada() {
    }

    public VagaImportada(FonteVagas fonte, String externoId) {
        this.fonte = fonte;
        this.externoId = externoId;
        this.criadaEm = LocalDateTime.now();
        this.vistaEm = this.criadaEm;
    }

    /** Dá para publicar sem edição? Presencial e híbrida precisam de cidade e estado. */
    public boolean isCompleta() {
        return modelo == Modelo.REMOTO || (cidade != null && estado != null);
    }

    public Long getId() {
        return id;
    }

    public FonteVagas getFonte() {
        return fonte;
    }

    public String getExternoId() {
        return externoId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getLocalTexto() {
        return localTexto;
    }

    public void setLocalTexto(String localTexto) {
        this.localTexto = localTexto;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getLink() {
        return link;
    }

    public void setLink(String link) {
        this.link = link;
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

    public String getTecnologias() {
        return tecnologias;
    }

    public void setTecnologias(String tecnologias) {
        this.tecnologias = tecnologias;
    }

    public StatusImportacao getStatus() {
        return status;
    }

    public void setStatus(StatusImportacao status) {
        this.status = status;
    }

    public Long getVagaId() {
        return vagaId;
    }

    public void setVagaId(Long vagaId) {
        this.vagaId = vagaId;
    }

    public LocalDateTime getVistaEm() {
        return vistaEm;
    }

    public void setVistaEm(LocalDateTime vistaEm) {
        this.vistaEm = vistaEm;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }
}
