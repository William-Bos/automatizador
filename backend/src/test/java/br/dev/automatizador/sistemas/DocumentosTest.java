package br.dev.automatizador.sistemas;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DocumentosTest {

    @Test
    void validaCpf() {
        assertThat(Documentos.valido("529.982.247-25")).isTrue();
        assertThat(Documentos.valido("123.456.789-00")).isFalse();
        assertThat(Documentos.valido("111.111.111-11")).isFalse();
    }

    @Test
    void validaCnpj() {
        assertThat(Documentos.valido("11.222.333/0001-81")).isTrue();
        assertThat(Documentos.valido("11.222.333/0001-80")).isFalse();
    }

    @Test
    void formata() {
        assertThat(Documentos.formatar("52998224725")).isEqualTo("529.982.247-25");
        assertThat(Documentos.formatar("11222333000181")).isEqualTo("11.222.333/0001-81");
    }
}
