package br.com.degrau.pagamento;

import br.com.degrau.empresa.Empresa;
import br.com.degrau.vaga.Vaga;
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

/** Compra de destaque para uma vaga. */
@Entity
@Table(name = "pagamentos")
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vaga_id", nullable = false)
    private Vaga vaga;

    @Column(nullable = false, length = 30)
    private String plano;

    @Column(nullable = false)
    private int dias;

    @Column(nullable = false)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusPagamento status = StatusPagamento.PENDENTE;

    @Column(name = "gateway_preferencia_id", length = 100)
    private String gatewayPreferenciaId;

    @Column(name = "gateway_pagamento_id", length = 100)
    private String gatewayPagamentoId;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "pago_em")
    private LocalDateTime pagoEm;

    protected Pagamento() {
    }

    public Pagamento(Empresa empresa, Vaga vaga, String plano, int dias, BigDecimal valor) {
        this.empresa = empresa;
        this.vaga = vaga;
        this.plano = plano;
        this.dias = dias;
        this.valor = valor;
        this.criadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public Vaga getVaga() {
        return vaga;
    }

    public String getPlano() {
        return plano;
    }

    public int getDias() {
        return dias;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public StatusPagamento getStatus() {
        return status;
    }

    public void setStatus(StatusPagamento status) {
        this.status = status;
    }

    public String getGatewayPreferenciaId() {
        return gatewayPreferenciaId;
    }

    public void setGatewayPreferenciaId(String gatewayPreferenciaId) {
        this.gatewayPreferenciaId = gatewayPreferenciaId;
    }

    public String getGatewayPagamentoId() {
        return gatewayPagamentoId;
    }

    public void setGatewayPagamentoId(String gatewayPagamentoId) {
        this.gatewayPagamentoId = gatewayPagamentoId;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getPagoEm() {
        return pagoEm;
    }

    public void setPagoEm(LocalDateTime pagoEm) {
        this.pagoEm = pagoEm;
    }
}
