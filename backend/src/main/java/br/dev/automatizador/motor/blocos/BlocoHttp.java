package br.dev.automatizador.motor.blocos;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.dev.automatizador.motor.Bloco;
import br.dev.automatizador.motor.Contexto;
import br.dev.automatizador.motor.DefinicaoBloco;
import br.dev.automatizador.motor.DefinicaoBloco.Campo;
import br.dev.automatizador.motor.DefinicaoBloco.Opcao;
import br.dev.automatizador.motor.FalhaPasso;
import br.dev.automatizador.motor.Resultado;
import br.dev.automatizador.robo.Fluxo.No;

@Component
public class BlocoHttp implements Bloco {

    private final HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final ObjectMapper json;

    public BlocoHttp(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public DefinicaoBloco definicao() {
        return new DefinicaoBloco("http", "Chamar API", "Planilhas e dados",
                "Envia ou busca dados em outro sistema pela internet (API).", "webhook",
                List.of(Campo.selecao("metodo", "Ação", List.of(
                                new Opcao("GET", "Buscar (GET)"), new Opcao("POST", "Enviar (POST)"),
                                new Opcao("PUT", "Atualizar (PUT)")), "GET", null),
                        Campo.texto("url", "Endereço", true, "Ex.: https://api.sistema.com/pedidos"),
                        Campo.multilinha("corpo", "Dados enviados (JSON)", false, "Ex.: {\"pedido\": \"{{linha.numero}}\"}"),
                        Campo.variavel("variavel", "Guardar resposta como", "resposta")),
                DefinicaoBloco.SAIDA_UNICA, 3, false);
    }

    @Override
    public Resultado executar(No no, Contexto ctx) {
        var url = ctx.endereco(ctx.texto(no, "url"));
        var metodo = no.texto("metodo").isBlank() ? "GET" : no.texto("metodo");
        var corpo = ctx.texto(no, "corpo");
        var pedido = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json").header("Accept", "application/json")
                .method(metodo, corpo.isBlank() ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(corpo))
                .build();
        HttpResponse<String> resposta;
        try {
            resposta = cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
        } catch (java.io.IOException e) {
            throw new FalhaPasso("Não consegui falar com " + URI.create(url).getHost() + ": " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaPasso("Chamada interrompida");
        }
        if (resposta.statusCode() >= 500) {
            throw new FalhaPasso("A API respondeu " + resposta.statusCode());
        }
        if (resposta.statusCode() >= 400) {
            throw new FalhaPasso("A API recusou (" + resposta.statusCode() + "): " + resumo(resposta.body()), false);
        }
        Object dados;
        try {
            dados = resposta.body().isBlank() ? null : json.readValue(resposta.body(), Object.class);
        } catch (java.io.IOException e) {
            dados = resposta.body();
        }
        ctx.definir(no.texto("variavel"), dados);
        return Resultado.ok(metodo + " " + url + " → " + resposta.statusCode(), dados);
    }

    private static String resumo(String texto) {
        return texto.length() > 200 ? texto.substring(0, 200) + "…" : texto;
    }
}
