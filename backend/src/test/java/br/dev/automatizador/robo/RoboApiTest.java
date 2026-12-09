package br.dev.automatizador.robo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import br.dev.automatizador.BaseIntegracao;

class RoboApiTest extends BaseIntegracao {

    @Test
    void criaRoboComInicioPadraoEValidaDesenho() {
        var criado = http.postForEntity("/api/robos", Map.of("nome", "Meu robô"), Map.class);
        assertThat(criado.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        var semInicio = Map.of("nome", "Quebrado", "fluxo", Map.of("nos", List.of(), "ligacoes", List.of()));
        var erro = http.postForEntity("/api/robos", semInicio, Map.class);
        assertThat(erro.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(erro.getBody().get("detail")).asString().contains("Quando começar");
    }

    @Test
    void agendadoGanhaProximaExecucaoEPausadoPerde() {
        var id = roboPorNome("Baixar pedidos novos");
        assertThat(jdbc.queryForObject("SELECT proxima_execucao IS NOT NULL FROM robo WHERE id = ?", Boolean.class, id)).isTrue();
        http.postForEntity("/api/robos/" + id + "/ativar", Map.of("ativo", false), Map.class);
        assertThat(jdbc.queryForObject("SELECT proxima_execucao IS NULL FROM robo WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void modelosProntosViramRobos() {
        var modelos = http.getForObject("/api/modelos", List.class);
        assertThat(modelos).hasSize(4);
        var novo = http.postForEntity("/api/modelos/consultar-pedidos/usar", null, Map.class);
        assertThat(novo.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM robo", Integer.class)).isEqualTo(5);
    }

    @Test
    void catalogoDeBlocosTemTodosOsTipos() {
        var blocos = http.getForObject("/api/blocos", List.class);
        assertThat(blocos).hasSize(18);
    }
}
