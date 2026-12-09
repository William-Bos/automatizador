package br.dev.automatizador.arquivo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import br.dev.automatizador.config.RegraNegocio;

/** Lê e grava planilhas CSV e Excel como listas de linhas (coluna → valor). */
public final class Planilhas {

    public static final String TIPO_CSV = "text/csv";
    public static final String TIPO_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private Planilhas() {
    }

    public static boolean ehExcel(String nome) {
        return nome.toLowerCase().endsWith(".xlsx");
    }

    public static List<Map<String, Object>> ler(String nome, byte[] conteudo) {
        try {
            return ehExcel(nome) ? lerExcel(conteudo) : lerCsv(conteudo);
        } catch (IOException | RuntimeException e) {
            throw new RegraNegocio("Não consegui ler a planilha " + nome + ": " + e.getMessage());
        }
    }

    private static List<Map<String, Object>> lerCsv(byte[] conteudo) throws IOException {
        var texto = new String(conteudo, StandardCharsets.UTF_8);
        if (texto.startsWith("﻿")) {
            texto = texto.substring(1);
        }
        var primeiraLinha = texto.lines().findFirst().orElse("");
        char separador = primeiraLinha.chars().filter(c -> c == ';').count() >= primeiraLinha.chars().filter(c -> c == ',').count() ? ';' : ',';
        var formato = CSVFormat.DEFAULT.builder().setDelimiter(separador).setHeader().setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true).setTrim(true).get();
        var linhas = new ArrayList<Map<String, Object>>();
        try (var parser = CSVParser.parse(texto, formato)) {
            for (var registro : parser) {
                var linha = new LinkedHashMap<String, Object>();
                for (var coluna : parser.getHeaderNames()) {
                    linha.put(coluna, registro.isMapped(coluna) && registro.isSet(coluna) ? registro.get(coluna) : "");
                }
                if (linha.values().stream().anyMatch(v -> !String.valueOf(v).isBlank())) {
                    linhas.add(linha);
                }
            }
        }
        return linhas;
    }

    private static List<Map<String, Object>> lerExcel(byte[] conteudo) throws IOException {
        var linhas = new ArrayList<Map<String, Object>>();
        var formatador = new DataFormatter(java.util.Locale.of("pt", "BR"));
        try (var livro = new XSSFWorkbook(new ByteArrayInputStream(conteudo))) {
            Sheet aba = livro.getSheetAt(0);
            Row cabecalho = aba.getRow(aba.getFirstRowNum());
            if (cabecalho == null) {
                return linhas;
            }
            var colunas = new ArrayList<String>();
            for (Cell c : cabecalho) {
                colunas.add(formatador.formatCellValue(c).trim());
            }
            for (int r = aba.getFirstRowNum() + 1; r <= aba.getLastRowNum(); r++) {
                Row linhaExcel = aba.getRow(r);
                if (linhaExcel == null) {
                    continue;
                }
                var linha = new LinkedHashMap<String, Object>();
                for (int c = 0; c < colunas.size(); c++) {
                    linha.put(colunas.get(c), formatador.formatCellValue(linhaExcel.getCell(c)).trim());
                }
                if (linha.values().stream().anyMatch(v -> !String.valueOf(v).isBlank())) {
                    linhas.add(linha);
                }
            }
        }
        return linhas;
    }

    public static byte[] gravar(String nome, List<?> linhas) {
        var colunas = new LinkedHashSet<String>();
        var mapas = new ArrayList<Map<?, ?>>();
        for (Object linha : linhas) {
            Map<?, ?> mapa = linha instanceof Map<?, ?> m ? m : Map.of("valor", String.valueOf(linha));
            mapas.add(mapa);
            mapa.keySet().forEach(k -> colunas.add(String.valueOf(k)));
        }
        try {
            return ehExcel(nome) ? gravarExcel(colunas, mapas) : gravarCsv(colunas, mapas);
        } catch (IOException e) {
            throw new RegraNegocio("Não consegui gerar a planilha " + nome + ": " + e.getMessage());
        }
    }

    private static byte[] gravarCsv(LinkedHashSet<String> colunas, List<Map<?, ?>> linhas) throws IOException {
        var saida = new ByteArrayOutputStream();
        saida.write(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}); // BOM para o Excel abrir com acentos
        var formato = CSVFormat.DEFAULT.builder().setDelimiter(';').setHeader(colunas.toArray(String[]::new)).get();
        try (var escritor = new OutputStreamWriter(saida, StandardCharsets.UTF_8); var csv = new CSVPrinter(escritor, formato)) {
            for (var linha : linhas) {
                var valores = new ArrayList<String>();
                for (var c : colunas) {
                    var v = linha.get(c);
                    valores.add(v == null ? "" : String.valueOf(v));
                }
                csv.printRecord(valores);
            }
        }
        return saida.toByteArray();
    }

    private static byte[] gravarExcel(LinkedHashSet<String> colunas, List<Map<?, ?>> linhas) throws IOException {
        try (var livro = new XSSFWorkbook(); var saida = new ByteArrayOutputStream()) {
            var aba = livro.createSheet("Dados");
            var negrito = livro.createCellStyle();
            var fonte = livro.createFont();
            fonte.setBold(true);
            negrito.setFont(fonte);
            var cab = aba.createRow(0);
            int i = 0;
            for (var c : colunas) {
                var cel = cab.createCell(i++);
                cel.setCellValue(c);
                cel.setCellStyle(negrito);
            }
            int r = 1;
            for (var linha : linhas) {
                var row = aba.createRow(r++);
                int col = 0;
                for (var c : colunas) {
                    var v = linha.get(c);
                    row.createCell(col++).setCellValue(v == null ? "" : String.valueOf(v));
                }
            }
            for (int c = 0; c < colunas.size(); c++) {
                aba.autoSizeColumn(c);
            }
            livro.write(saida);
            return saida.toByteArray();
        }
    }

    public static String tipoDe(String nome) {
        return ehExcel(nome) ? TIPO_XLSX : nome.toLowerCase().endsWith(".csv") ? TIPO_CSV : "application/octet-stream";
    }

}
