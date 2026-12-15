package br.dev.automatizador.robo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

import org.junit.jupiter.api.Test;

import br.dev.automatizador.config.RegraNegocio;

class AgendaTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");

    private static Fluxo.No gatilho(Object... config) {
        var mapa = new java.util.HashMap<String, Object>();
        for (int i = 0; i < config.length; i += 2) {
            mapa.put((String) config[i], config[i + 1]);
        }
        return new Fluxo.No("g", "gatilho", "", null, mapa);
    }

    @Test
    void diasUteisPulaFimDeSemana() {
        var cron = Agenda.cron(gatilho("frequencia", "dias_uteis", "hora", "07:30"));
        // sexta 11/12/2026 às 08h (SP) → próxima é segunda 14/12 às 7h30
        var proxima = Agenda.proxima(cron, Instant.parse("2026-12-11T11:00:00Z"), SP);
        assertThat(proxima).isEqualTo(Instant.parse("2026-12-14T10:30:00Z"));
    }

    @Test
    void aCadaHoras() {
        var cron = Agenda.cron(gatilho("frequencia", "a_cada_horas", "hora", "08:15", "intervaloHoras", 4));
        var proxima = Agenda.proxima(cron, Instant.parse("2026-12-09T12:00:00Z"), SP); // 9h em SP
        assertThat(proxima).isEqualTo(Instant.parse("2026-12-09T15:15:00Z")); // 12h15 em SP
    }

    @Test
    void horarioInvalido() {
        assertThatThrownBy(() -> Agenda.cron(gatilho("frequencia", "diario", "hora", "25h")))
                .isInstanceOf(RegraNegocio.class);
    }

    @Test
    void padraoEDiasUteisAsSete() {
        assertThat(Agenda.cron(new Fluxo.No("g", "gatilho", "", null, Map.of()))).isEqualTo("0 0 7 * * MON-FRI");
    }
}
