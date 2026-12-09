package br.dev.automatizador.config;

public class RegraNegocio extends RuntimeException {
    public RegraNegocio(String mensagem) {
        super(mensagem);
    }
}
