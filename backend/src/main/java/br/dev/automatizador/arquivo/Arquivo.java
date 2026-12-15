package br.dev.automatizador.arquivo;

import java.time.Instant;

import jakarta.persistence.Basic;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Arquivo {

    public static final String ENTRADA = "ENTRADA";
    public static final String GERADO = "GERADO";
    public static final String BAIXADO = "BAIXADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    private String tipo;
    private long tamanho;
    private String origem;
    private Long execucaoId;

    @Basic(fetch = FetchType.LAZY)
    private byte[] conteudo;

    private Instant criadoEm;

    protected Arquivo() {
    }

    public Arquivo(String nome, String tipo, byte[] conteudo, String origem, Long execucaoId, Instant criadoEm) {
        this.nome = nome;
        this.tipo = tipo;
        this.conteudo = conteudo;
        this.tamanho = conteudo.length;
        this.origem = origem;
        this.execucaoId = execucaoId;
        this.criadoEm = criadoEm;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getTipo() { return tipo; }
    public long getTamanho() { return tamanho; }
    public String getOrigem() { return origem; }
    public Long getExecucaoId() { return execucaoId; }
    public byte[] getConteudo() { return conteudo; }
    public Instant getCriadoEm() { return criadoEm; }
}
