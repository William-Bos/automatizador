package br.dev.automatizador.execucao;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Registro de um bloco executado: o que fez, quanto tempo levou, quantas tentativas e o print da tela. */
@Entity
public class Passo {

    public static final String OK = "OK";
    public static final String FALHA = "FALHA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long execucaoId;
    private int ordem;

    @Column(name = "no_id")
    private String noId;

    private String tipo;
    private String rotulo;
    private Integer itemIndice;
    private String status;
    private int tentativas = 1;
    private Instant iniciadoEm;
    private long duracaoMs;
    private String detalhe;

    @JdbcTypeCode(SqlTypes.JSON)
    private java.util.Map<String, Object> saida;

    private boolean temPrint;

    protected Passo() {
    }

    public Passo(Long execucaoId, int ordem, String noId, String tipo, String rotulo, Integer itemIndice, Instant iniciadoEm) {
        this.execucaoId = execucaoId;
        this.ordem = ordem;
        this.noId = noId;
        this.tipo = tipo;
        this.rotulo = rotulo;
        this.itemIndice = itemIndice;
        this.iniciadoEm = iniciadoEm;
    }

    public Long getId() { return id; }
    public Long getExecucaoId() { return execucaoId; }
    public int getOrdem() { return ordem; }
    public String getNoId() { return noId; }
    public String getTipo() { return tipo; }
    public String getRotulo() { return rotulo; }
    public Integer getItemIndice() { return itemIndice; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getTentativas() { return tentativas; }
    public void setTentativas(int tentativas) { this.tentativas = tentativas; }
    public Instant getIniciadoEm() { return iniciadoEm; }
    public long getDuracaoMs() { return duracaoMs; }
    public void setDuracaoMs(long duracaoMs) { this.duracaoMs = duracaoMs; }
    public String getDetalhe() { return detalhe; }
    public void setDetalhe(String detalhe) { this.detalhe = detalhe; }
    public Object getSaida() { return saida == null ? null : saida.get("v"); }
    public void setSaida(Object saida) { this.saida = embrulhar(saida); }
    public boolean isTemPrint() { return temPrint; }
    public void setTemPrint(boolean temPrint) { this.temPrint = temPrint; }

    /** O Hibernate grava JSON a partir de mapas: o valor (lista, texto, objeto) vai dentro de "v". */
    private static java.util.Map<String, Object> embrulhar(Object valor) {
        if (valor == null) {
            return null;
        }
        var mapa = new java.util.HashMap<String, Object>();
        mapa.put("v", valor);
        return mapa;
    }
}
