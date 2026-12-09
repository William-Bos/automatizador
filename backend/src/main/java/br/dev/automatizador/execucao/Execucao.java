package br.dev.automatizador.execucao;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;


import br.dev.automatizador.config.JsonTexto;
import br.dev.automatizador.robo.Robo;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class Execucao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "robo_id")
    private Robo robo;

    @Enumerated(EnumType.STRING)
    private StatusExecucao status = StatusExecucao.NA_FILA;

    @Enumerated(EnumType.STRING)
    private OrigemExecucao origem;

    @Convert(converter = JsonTexto.class)
    private Object entrada = new HashMap<>();

    private Long execucaoOrigemId;
    private Instant criadaEm;
    private Instant iniciadaEm;
    private Instant finalizadaEm;
    private int itensTotal;
    private int itensOk;
    private int itensFalha;
    private String erro;

    protected Execucao() {
    }

    public Execucao(Robo robo, OrigemExecucao origem, Map<String, Object> entrada, Instant criadaEm) {
        this.robo = robo;
        this.origem = origem;
        this.entrada = entrada == null ? new HashMap<>() : entrada;
        this.criadaEm = criadaEm;
    }

    public Long getId() { return id; }
    public Robo getRobo() { return robo; }
    public StatusExecucao getStatus() { return status; }
    public void setStatus(StatusExecucao status) { this.status = status; }
    public OrigemExecucao getOrigem() { return origem; }
    @SuppressWarnings("unchecked")
    public Map<String, Object> getEntrada() {
        return entrada instanceof Map<?, ?> m ? (Map<String, Object>) m : new HashMap<>();
    }
    public Long getExecucaoOrigemId() { return execucaoOrigemId; }
    public void setExecucaoOrigemId(Long execucaoOrigemId) { this.execucaoOrigemId = execucaoOrigemId; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getIniciadaEm() { return iniciadaEm; }
    public void setIniciadaEm(Instant iniciadaEm) { this.iniciadaEm = iniciadaEm; }
    public Instant getFinalizadaEm() { return finalizadaEm; }
    public void setFinalizadaEm(Instant finalizadaEm) { this.finalizadaEm = finalizadaEm; }
    public int getItensTotal() { return itensTotal; }
    public void setItensTotal(int itensTotal) { this.itensTotal = itensTotal; }
    public int getItensOk() { return itensOk; }
    public void setItensOk(int itensOk) { this.itensOk = itensOk; }
    public int getItensFalha() { return itensFalha; }
    public void setItensFalha(int itensFalha) { this.itensFalha = itensFalha; }
    public String getErro() { return erro; }
    public void setErro(String erro) { this.erro = erro; }
}
