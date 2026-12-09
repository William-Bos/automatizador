package br.dev.automatizador.execucao;

import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Uma linha processada dentro de um bloco "Repetir para cada" (ex.: um cliente da planilha). */
@Entity
@Table(name = "item_execucao")
public class ItemExecucao {

    public static final String PENDENTE = "PENDENTE";
    public static final String OK = "OK";
    public static final String FALHA = "FALHA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long execucaoId;

    @Column(name = "no_id")
    private String noId;

    private int indice;

    @JdbcTypeCode(SqlTypes.JSON)
    private java.util.Map<String, Object> dados;

    private String status = PENDENTE;
    private String erro;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> resultado;

    protected ItemExecucao() {
    }

    public ItemExecucao(Long execucaoId, String noId, int indice, Object dados) {
        this.execucaoId = execucaoId;
        this.noId = noId;
        this.indice = indice;
        this.dados = embrulhar(dados);
    }

    public Long getId() { return id; }
    public Long getExecucaoId() { return execucaoId; }
    public String getNoId() { return noId; }
    public int getIndice() { return indice; }
    public Object getDados() { return dados == null ? null : dados.get("v"); }
    public void setDados(Object dados) { this.dados = embrulhar(dados); }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getErro() { return erro; }
    public void setErro(String erro) { this.erro = erro; }
    public Map<String, Object> getResultado() { return resultado; }
    public void setResultado(Map<String, Object> resultado) { this.resultado = resultado; }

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
