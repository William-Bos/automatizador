package br.dev.automatizador.execucao;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.dev.automatizador.config.NaoEncontrado;
import br.dev.automatizador.config.RegraNegocio;
import br.dev.automatizador.robo.Gatilho;
import br.dev.automatizador.robo.RoboRepository;

/** Outro sistema avisa o robô (ex.: loja virtual quando entra um pedido). O corpo vira {{entrada}}. */
@RestController
public class WebhookController {

    private final RoboRepository robos;
    private final ServicoExecucoes execucoes;

    public WebhookController(RoboRepository robos, ServicoExecucoes execucoes) {
        this.robos = robos;
        this.execucoes = execucoes;
    }

    @PostMapping({"/webhook/{token}", "/api/webhook/{token}"})
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> receber(@PathVariable String token, @RequestBody(required = false) Map<String, Object> corpo) {
        var robo = robos.findByWebhookToken(token).orElseThrow(() -> new NaoEncontrado("Endereço de webhook desconhecido"));
        if (robo.getGatilho() != Gatilho.WEBHOOK) {
            throw new RegraNegocio("Esse robô não começa por webhook");
        }
        var execucao = execucoes.enfileirar(robo, OrigemExecucao.WEBHOOK, corpo);
        return Map.of("recebido", true, "execucao", execucao.getId());
    }
}
