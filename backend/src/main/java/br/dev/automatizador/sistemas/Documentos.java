package br.dev.automatizador.sistemas;

/** Validação de CPF e CNPJ pelos dígitos verificadores, como um sistema de gestão de verdade faria. */
public final class Documentos {

    private Documentos() {
    }

    public static String digitos(String doc) {
        return doc == null ? "" : doc.replaceAll("\\D", "");
    }

    public static boolean valido(String doc) {
        var d = digitos(doc);
        return d.length() == 11 ? cpfValido(d) : d.length() == 14 && cnpjValido(d);
    }

    static boolean cpfValido(String d) {
        if (d.chars().distinct().count() == 1) {
            return false;
        }
        for (int t = 9; t < 11; t++) {
            int soma = 0;
            for (int i = 0; i < t; i++) {
                soma += (d.charAt(i) - '0') * (t + 1 - i);
            }
            int dv = (soma * 10) % 11 % 10;
            if (dv != d.charAt(t) - '0') {
                return false;
            }
        }
        return true;
    }

    static boolean cnpjValido(String d) {
        if (d.chars().distinct().count() == 1) {
            return false;
        }
        int[] pesos1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int[] pesos2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        return dv(d, pesos1) == d.charAt(12) - '0' && dv(d, pesos2) == d.charAt(13) - '0';
    }

    private static int dv(String d, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (d.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    public static String formatar(String doc) {
        var d = digitos(doc);
        if (d.length() == 11) {
            return d.replaceFirst("(\\d{3})(\\d{3})(\\d{3})(\\d{2})", "$1.$2.$3-$4");
        }
        if (d.length() == 14) {
            return d.replaceFirst("(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})", "$1.$2.$3/$4-$5");
        }
        return doc;
    }
}
