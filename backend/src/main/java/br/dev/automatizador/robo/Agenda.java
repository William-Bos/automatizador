package br.dev.automatizador.robo;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;

import org.springframework.scheduling.support.CronExpression;

import br.dev.automatizador.config.RegraNegocio;
import br.dev.automatizador.robo.Fluxo.No;

/** Converte "todo dia às 7h" em expressão cron e calcula a próxima vez. */
public final class Agenda {

    private Agenda() {
    }

    public static String cron(No gatilho) {
        var frequencia = gatilho.texto("frequencia").isBlank() ? "dias_uteis" : gatilho.texto("frequencia");
        LocalTime hora;
        try {
            hora = LocalTime.parse(gatilho.texto("hora").isBlank() ? "07:00" : gatilho.texto("hora"));
        } catch (DateTimeParseException e) {
            throw new RegraNegocio("Horário inválido no bloco \"Quando começar\". Use o formato 07:30");
        }
        return switch (frequencia) {
            case "diario" -> "0 %d %d * * *".formatted(hora.getMinute(), hora.getHour());
            case "dias_uteis" -> "0 %d %d * * MON-FRI".formatted(hora.getMinute(), hora.getHour());
            case "a_cada_horas" -> {
                int horas = Math.max(1, Math.min(12, gatilho.inteiro("intervaloHoras", 2)));
                yield "0 %d %d/%d * * *".formatted(hora.getMinute(), hora.getHour() % horas, horas);
            }
            default -> throw new RegraNegocio("Frequência desconhecida: " + frequencia);
        };
    }

    public static Instant proxima(String cron, Instant depoisDe, ZoneId fuso) {
        ZonedDateTime proxima = CronExpression.parse(cron).next(depoisDe.atZone(fuso));
        return proxima == null ? null : proxima.toInstant();
    }
}
