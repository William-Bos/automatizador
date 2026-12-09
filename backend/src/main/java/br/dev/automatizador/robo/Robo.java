package br.dev.automatizador.robo;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Robo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    private String descricao = "";
    private boolean ativo = true;

    @JdbcTypeCode(SqlTypes.JSON)
    private Fluxo fluxo;

    @Enumerated(EnumType.STRING)
    private Gatilho gatilho = Gatilho.MANUAL;

    private String agendaCron;
    private Instant proximaExecucao;
    private String webhookToken;

    @Column(name = "minutos_economizados_por_item")
    private int minutosPorItem = 2;

    private Instant criadoEm;
    private Instant atualizadoEm;

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao == null ? "" : descricao; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Fluxo getFluxo() { return fluxo; }
    public void setFluxo(Fluxo fluxo) { this.fluxo = fluxo; }
    public Gatilho getGatilho() { return gatilho; }
    public void setGatilho(Gatilho gatilho) { this.gatilho = gatilho; }
    public String getAgendaCron() { return agendaCron; }
    public void setAgendaCron(String agendaCron) { this.agendaCron = agendaCron; }
    public Instant getProximaExecucao() { return proximaExecucao; }
    public void setProximaExecucao(Instant proximaExecucao) { this.proximaExecucao = proximaExecucao; }
    public String getWebhookToken() { return webhookToken; }
    public void setWebhookToken(String webhookToken) { this.webhookToken = webhookToken; }
    public int getMinutosPorItem() { return minutosPorItem; }
    public void setMinutosPorItem(int minutosPorItem) { this.minutosPorItem = minutosPorItem; }
    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(Instant atualizadoEm) { this.atualizadoEm = atualizadoEm; }
}
