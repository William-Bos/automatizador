package br.dev.automatizador.motor;

public class ExecucaoCancelada extends RuntimeException {
    public ExecucaoCancelada() {
        super("Execução cancelada pelo usuário");
    }
}
