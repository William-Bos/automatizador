package br.dev.automatizador.config;

import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "automatizador")
public record Propriedades(
        String enderecoInterno,
        ZoneId fuso,
        int trabalhadores,
        long filaIntervaloMs,
        boolean navegadorVisivel,
        double gestaoInstabilidade,
        List<String> origensPermitidas,
        int manterExecucoesDias) {
}
