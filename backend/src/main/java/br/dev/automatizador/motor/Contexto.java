package br.dev.automatizador.motor;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.dev.automatizador.robo.Fluxo.No;

/** Estado de uma execução: variáveis, navegador e acesso a arquivos. */
public class Contexto {

    private final long execucaoId;
    private final Map<String, Object> variaveis = new HashMap<>();
    private final Navegador navegador;
    private final Arquivos arquivos;
    private final String enderecoInterno;
    private final Clock relogio;
    private final ZoneId fuso;
    private final Map<String, List<Map<String, Object>>> reprocessar;

    public interface Arquivos {
        byte[] ler(String nome);

        void salvar(String nome, String tipo, byte[] conteudo, String origem);
    }

    public Contexto(long execucaoId, Map<String, Object> entrada, Navegador navegador, Arquivos arquivos,
                    String enderecoInterno, Clock relogio, ZoneId fuso,
                    Map<String, List<Map<String, Object>>> reprocessar) {
        this.execucaoId = execucaoId;
        this.navegador = navegador;
        this.arquivos = arquivos;
        this.enderecoInterno = enderecoInterno.replaceAll("/$", "");
        this.relogio = relogio;
        this.fuso = fuso;
        this.reprocessar = reprocessar == null ? Map.of() : reprocessar;
        variaveis.put("entrada", entrada == null ? Map.of() : entrada);
        var hoje = LocalDate.now(relogio.withZone(fuso));
        variaveis.put("hoje", hoje.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        variaveis.put("data", hoje.format(DateTimeFormatter.ISO_LOCAL_DATE));
        variaveis.put("execucao", execucaoId);
    }

    public long execucaoId() { return execucaoId; }
    public Map<String, Object> variaveis() { return variaveis; }
    public Navegador navegador() { return navegador; }
    public Arquivos arquivos() { return arquivos; }
    public Clock relogio() { return relogio; }
    public ZoneId fuso() { return fuso; }
    public Map<String, List<Map<String, Object>>> reprocessar() { return reprocessar; }

    public String texto(No no, String campo) {
        return Modelo.resolverTexto(no.texto(campo), variaveis);
    }

    public Object valor(No no, String campo) {
        return Modelo.resolver(no.texto(campo), variaveis);
    }

    /** Endereços que começam com "/" apontam para os sistemas internos (portal do fornecedor e gestão). */
    public String endereco(String url) {
        return url.startsWith("/") ? enderecoInterno + url : url;
    }

    public void definir(String nome, Object valor) {
        variaveis.put(nome.trim(), valor);
    }
}
