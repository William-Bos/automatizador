package br.dev.automatizador.execucao;

import java.util.Map;


import br.dev.automatizador.config.JsonTexto;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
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

    @Convert(converter = JsonTexto.class)
    private Object dados;

    private String status = PENDENTE;
    private String erro;

    @Convert(converter = JsonTexto.class)
    private Object resultado;

    protected ItemExecucao() {
    }

    public ItemExecucao(Long execucaoId, String noId, int indice, Object dados) {
        this.execucaoId = execucaoId;
        this.noId = noId;
        this.indice = indice;
        this.dados = dados;
    }

    public Long getId() { return id; }
    public Long getExecucaoId() { return execucaoId; }
    public String getNoId() { return noId; }
    public int getIndice() { return indice; }
    public Object getDados() { return dados; }
    public void setDados(Object dados) { this.dados = dados; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getErro() { return erro; }
    public void setErro(String erro) { this.erro = erro; }
    public Object getResultado() { return resultado; }
    public void setResultado(Map<String, Object> resultado) { this.resultado = resultado; }

}
