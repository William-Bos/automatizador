package br.dev.automatizador.motor;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ModeloTest {

    private final Map<String, Object> vars = Map.of(
            "cliente", Map.of("Nome", "Ana", "CPF/CNPJ", "529.982.247-25", "E-mail", "ana@email.com"),
            "pedidos", List.of(Map.of("Pedido", "HZ-1"), Map.of("Pedido", "HZ-2")),
            "data", "2026-12-09");

    @Test
    void trocaMarcacoesPorValores() {
        assertThat(Modelo.resolverTexto("Olá {{cliente.Nome}}, CPF {{ cliente.CPF/CNPJ }}", vars))
                .isEqualTo("Olá Ana, CPF 529.982.247-25");
    }

    @Test
    void aceitaNomeDeColunaSemAcentoEMaiusculas() {
        assertThat(Modelo.resolverTexto("{{cliente.email}} {{cliente.nome}}", vars)).isEqualTo("ana@email.com Ana");
    }

    @Test
    void marcacaoSozinhaDevolveOValorOriginal() {
        assertThat(Modelo.resolver("{{pedidos}}", vars)).isInstanceOf(List.class);
        assertThat(Modelo.resolver("{{pedidos.1.Pedido}}", vars)).isEqualTo("HZ-2");
        assertThat(Modelo.resolver("{{pedidos.total}}", vars)).isEqualTo(2);
    }

    @Test
    void variavelInexistenteViraVazio() {
        assertThat(Modelo.resolverTexto("[{{nada.aqui}}]", vars)).isEqualTo("[]");
        assertThat(Modelo.resolverTexto("pedidos-{{data}}.xlsx", vars)).isEqualTo("pedidos-2026-12-09.xlsx");
    }
}
