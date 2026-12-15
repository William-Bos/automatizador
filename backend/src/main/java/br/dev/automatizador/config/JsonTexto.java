package br.dev.automatizador.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Grava valores livres (linha de planilha, dados recebidos, saída de um passo) como texto JSON.
 * Diferente do jsonb, mantém a ordem das colunas como vieram da planilha.
 */
@Converter
public class JsonTexto implements AttributeConverter<Object, String> {

    private static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules();

    @Override
    public String convertToDatabaseColumn(Object valor) {
        if (valor == null) {
            return null;
        }
        try {
            return JSON.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Valor não pode virar JSON", e);
        }
    }

    @Override
    public Object convertToEntityAttribute(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return JSON.readValue(texto, Object.class);
        } catch (JsonProcessingException e) {
            return texto;
        }
    }
}
