package br.dev.automatizador.painel;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Usado pelo serviço de hospedagem e pela rotina que mantém o servidor acordado. */
@RestController
public class SaudeController {

    @GetMapping({"/api/saude", "/saude"})
    public Map<String, String> saude() {
        return Map.of("status", "ok");
    }
}
